package org.midorinext.android.storage.bookmarks

import android.content.Context
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import mozilla.appservices.places.BookmarkRoot
import mozilla.components.browser.storage.sync.PlacesBookmarksStorage
import mozilla.components.concept.storage.BookmarkInfo
import mozilla.components.concept.storage.BookmarkNode
import mozilla.components.concept.storage.BookmarkNodeType
import mozilla.components.concept.storage.BookmarksStorage
import mozilla.components.concept.storage.bookmarks.InsertableBookmarkTreeRoot
import org.midorinext.android.R
import org.midorinext.android.preferences.app.BookmarkSortOrder
import org.midorinext.android.suggest.Suggestion
import org.midorinext.android.suggest.SuggestionProvider
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton

data class BookmarkFolderChoice(
    val guid: String,
    val parentGuid: String?,
    val title: String?,
    val hasChildren: Boolean,
)

internal interface BookmarkAccessStore {
    fun recordAccess(guid: String, timestampMs: Long)
    fun lastAccessed(guid: String): Long
}

internal class SharedPrefsBookmarkAccessStore(context: Context) : BookmarkAccessStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun recordAccess(guid: String, timestampMs: Long) {
        prefs.edit().putLong(guid, timestampMs).apply()
    }

    override fun lastAccessed(guid: String): Long = prefs.getLong(guid, 0L)

    private companion object {
        const val PREFS_NAME = "hyperfox_bookmark_access"
    }
}

internal class InMemoryBookmarkAccessStore : BookmarkAccessStore {
    private val timestamps = ConcurrentHashMap<String, Long>()

    override fun recordAccess(guid: String, timestampMs: Long) {
        timestamps[guid] = timestampMs
    }

    override fun lastAccessed(guid: String): Long = timestamps[guid] ?: 0L
}

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class BookmarksRepository internal constructor(
    private val storage: BookmarksStorage,
    private val rootTitleProvider: (String) -> String?,
    private val accessStore: BookmarkAccessStore,
) : BookmarksStorage, SuggestionProvider {

    @Inject
    constructor(
        placesStorage: PlacesBookmarksStorage,
        @ApplicationContext context: Context,
    ) : this(
        storage = placesStorage,
        rootTitleProvider = { guid -> localizedRootTitle(context, guid) },
        accessStore = SharedPrefsBookmarkAccessStore(context),
    )

    val browseRootGuid: String = BROWSE_ROOT_GUID
    val defaultInsertParentGuid: String = DEFAULT_INSERT_PARENT_GUID

    val root: BookmarkNode = BookmarkNode(
        type = BookmarkNodeType.FOLDER,
        guid = browseRootGuid,
        title = rootTitleProvider(browseRootGuid) ?: "Bookmarks",
        parentGuid = null,
        position = null,
        url = null,
        dateAdded = 0L,
        lastModified = 0L,
        children = null,
    )

    private val mutationVersion = MutableStateFlow(0L)
    val mutations: StateFlow<Long> = mutationVersion.asStateFlow()
    private val pagingInvalidators = CopyOnWriteArrayList<() -> Unit>()

    fun notifyChanged() {
        mutationVersion.update { it + 1L }
        pagingInvalidators.forEach { it.invoke() }
    }

    fun isBuiltInRoot(guid: String): Boolean = isBuiltInRootGuid(guid)

    fun resolveInsertParentGuid(parentGuid: String?): String =
        if (parentGuid.isNullOrBlank() || parentGuid == browseRootGuid) {
            defaultInsertParentGuid
        } else {
            parentGuid
        }

    fun getBookmarksInFolderFlow(guid: String): Flow<List<BookmarkNode>> =
        mutationVersion.mapLatest {
            getTree(guid, recursive = false).getOrNull()?.children.orEmpty()
        }.flowOn(Dispatchers.IO)

    fun isUrlBookmarkedFlow(url: String): Flow<Boolean> =
        mutationVersion.mapLatest {
            if (url.isBlank()) {
                false
            } else {
                storage.getBookmarksWithUrl(url).getOrDefault(emptyList()).isNotEmpty()
            }
        }.distinctUntilChanged().flowOn(Dispatchers.IO)

    fun bookmarksPager(
        guid: String,
        sort: BookmarkSortOrder = BookmarkSortOrder.BOOKMARK_SORT_ALPHABETICAL,
    ): Flow<PagingData<BookmarkNode>> = Pager(pageConfig()) {
        PlacesBookmarksPagingSource(
            registerInvalidator = { pagingInvalidators.add(it) },
            unregisterInvalidator = { pagingInvalidators.remove(it) },
        ) {
            val children = getTree(guid, recursive = false).getOrNull()?.children.orEmpty()
            sortChildren(guid, children, sort)
        }
    }.flow

    suspend fun recordAccess(guid: String) = withContext(Dispatchers.IO) {
        accessStore.recordAccess(guid, System.currentTimeMillis())
        notifyChanged()
    }

    suspend fun reorderBookmark(guid: String, offset: Int) = withContext(Dispatchers.IO) {
        require(offset == -1 || offset == 1)
        if (isBuiltInRoot(guid)) return@withContext
        val node = storage.getBookmark(guid).getOrNull() ?: return@withContext
        val parentGuid = node.parentGuid ?: return@withContext
        if (parentGuid == browseRootGuid) return@withContext
        val siblings = storage.getTree(parentGuid, recursive = false).getOrNull()?.children
            .orEmpty()
            .sortedWith(CUSTOM_ORDER_COMPARATOR)
        val index = siblings.indexOfFirst { it.guid == guid }
        val target = index + offset
        if (index < 0 || target !in siblings.indices) return@withContext
        val result = storage.updateNode(
            guid = guid,
            info = BookmarkInfo(
                parentGuid = parentGuid,
                position = target.toUInt(),
                title = null,
                url = null,
            ),
        )
        if (result.isSuccess) {
            notifyChanged()
        }
    }

    fun folderChoices(guid: String): Flow<PagingData<BookmarkFolderChoice>> = Pager(pageConfig()) {
        PlacesBookmarksPagingSource(
            registerInvalidator = { pagingInvalidators.add(it) },
            unregisterInvalidator = { pagingInvalidators.remove(it) },
        ) {
            val children = getTree(guid, recursive = false).getOrNull()?.children.orEmpty()
                .filter { it.type == BookmarkNodeType.FOLDER }
            val sortedFolders = if (guid == browseRootGuid) {
                children.sortedBy { BUILT_IN_CHILD_ORDER.indexOf(it.guid).let { idx -> if (idx < 0) Int.MAX_VALUE else idx } }
            } else {
                children.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() })
            }
            sortedFolders.map { folder ->
                val hasSubfolders = storage.getTree(folder.guid, recursive = false).getOrNull()
                    ?.children.orEmpty()
                    .any { it.type == BookmarkNodeType.FOLDER }
                BookmarkFolderChoice(
                    guid = folder.guid,
                    parentGuid = folder.parentGuid,
                    title = folder.title,
                    hasChildren = hasSubfolders,
                )
            }
        }
    }.flow

    suspend fun folderAncestors(guid: String?): List<BookmarkFolderChoice> = withContext(Dispatchers.IO) {
        val path = mutableListOf<BookmarkFolderChoice>()
        val seen = mutableSetOf<String>()
        var current = guid
        while (current != null && current != browseRootGuid && seen.add(current)) {
            currentCoroutineContext().ensureActive()
            val node = getBookmark(current).getOrNull() ?: break
            path += BookmarkFolderChoice(node.guid, node.parentGuid, node.title, true)
            current = node.parentGuid
        }
        listOf(BookmarkFolderChoice(root.guid, null, root.title, true)) + path.asReversed()
    }

    private fun pageConfig() = PagingConfig(
        pageSize = 50,
        initialLoadSize = 100,
        prefetchDistance = 25,
        maxSize = 300,
        enablePlaceholders = false,
    )

    override suspend fun addFolder(
        parentGuid: String,
        title: String,
        position: UInt?,
    ): Result<String> = withContext(Dispatchers.IO) {
        val targetParent = resolveInsertParentGuid(parentGuid)
        storage.addFolder(targetParent, title, position).also { result ->
            if (result.isSuccess) notifyChanged()
        }
    }

    override suspend fun addItem(
        parentGuid: String,
        url: String,
        title: String,
        position: UInt?,
    ): Result<String> = withContext(Dispatchers.IO) {
        val targetParent = resolveInsertParentGuid(parentGuid)
        storage.addItem(targetParent, url, title, position).also { result ->
            if (result.isSuccess) notifyChanged()
        }
    }

    override suspend fun addSeparator(
        parentGuid: String,
        position: UInt?,
    ): Result<String> = withContext(Dispatchers.IO) {
        val targetParent = resolveInsertParentGuid(parentGuid)
        storage.addSeparator(targetParent, position).also { result ->
            if (result.isSuccess) notifyChanged()
        }
    }

    override suspend fun insertTree(tree: InsertableBookmarkTreeRoot): Result<String> =
        insertTreeWithProgress(tree)

    suspend fun insertTreeWithProgress(
        tree: InsertableBookmarkTreeRoot,
        onProgress: (Int) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        val normalizedTree = if (tree.parentGuid == browseRootGuid || tree.parentGuid.isBlank()) {
            tree.copy(parentGuid = defaultInsertParentGuid)
        } else {
            tree
        }
        try {
            val result = storage.insertTree(normalizedTree)
            if (result.isSuccess) {
                onProgress(1)
                notifyChanged()
            }
            result
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    override suspend fun deleteNode(guid: String): Result<Boolean> = deleteNodeWithProgress(guid)

    suspend fun deleteNodeWithProgress(
        guid: String,
        onProgress: (Int) -> Unit = {},
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (isBuiltInRoot(guid)) {
            return@withContext Result.failure(
                IllegalArgumentException("Built-in bookmark root cannot be deleted: $guid"),
            )
        }
        storage.deleteNode(guid).also { result ->
            if (result.getOrDefault(false)) {
                onProgress(1)
                notifyChanged()
            }
        }
    }

    override suspend fun countBookmarksInTrees(guids: List<String>): UInt = withContext(Dispatchers.IO) {
        storage.countBookmarksInTrees(guids)
    }

    suspend fun deleteBookmarksByUrl(url: String) = withContext(Dispatchers.IO) {
        val matches = storage.getBookmarksWithUrl(url).getOrDefault(emptyList())
        var deletedAny = false
        for (node in matches) {
            if (!isBuiltInRoot(node.guid)) {
                if (storage.deleteNode(node.guid).getOrDefault(false)) {
                    deletedAny = true
                }
            }
        }
        if (deletedAny) {
            notifyChanged()
        }
    }

    override suspend fun getBookmark(guid: String): Result<BookmarkNode?> = withContext(Dispatchers.IO) {
        if (guid == browseRootGuid) {
            return@withContext Result.success(root)
        }
        storage.getBookmark(guid).map { it?.withLocalizedTitles() }
    }

    override suspend fun getBookmarksWithUrl(url: String): Result<List<BookmarkNode>> = withContext(Dispatchers.IO) {
        storage.getBookmarksWithUrl(url).map { list -> list.map { it.withLocalizedTitles() } }
    }

    override suspend fun getRecentBookmarks(
        limit: Int,
        maxAge: Long?,
    ): Result<List<BookmarkNode>> = withContext(Dispatchers.IO) {
        storage.getRecentBookmarks(limit, maxAge).map { list -> list.map { it.withLocalizedTitles() } }
    }

    override suspend fun getTree(guid: String, recursive: Boolean): Result<BookmarkNode?> = withContext(Dispatchers.IO) {
        storage.getTree(guid, recursive).map { it?.withLocalizedTitles() }
    }

    override suspend fun searchBookmarks(query: String, limit: Int): Result<List<BookmarkNode>> = withContext(Dispatchers.IO) {
        if (query.isBlank()) {
            return@withContext getRecentBookmarks(limit, maxAge = null)
        }
        storage.searchBookmarks(query, limit).map { list -> list.map { it.withLocalizedTitles() } }
    }

    override suspend fun updateNode(guid: String, info: BookmarkInfo): Result<Unit> = withContext(Dispatchers.IO) {
        if (isBuiltInRoot(guid)) {
            return@withContext Result.failure(
                IllegalArgumentException("Built-in bookmark root cannot be modified: $guid"),
            )
        }
        if (info.parentGuid == browseRootGuid) {
            return@withContext Result.failure(
                IllegalArgumentException("Bookmarks cannot be moved directly into root________"),
            )
        }
        storage.updateNode(guid, info).also { result ->
            if (result.isSuccess) notifyChanged()
        }
    }

    override suspend fun getSuggestions(text: String): List<Suggestion> = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext emptyList()
        storage.searchBookmarks(text, 1).getOrDefault(emptyList()).mapNotNull { node ->
            val url = node.url?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Suggestion.OpenTabSuggestion(this@BookmarksRepository, text, node.title, url)
        }
    }

    override suspend fun warmUp() = withContext(Dispatchers.IO) {
        storage.warmUp()
    }

    override suspend fun runMaintenance(dbSizeLimit: UInt) = withContext(Dispatchers.IO) {
        storage.runMaintenance(dbSizeLimit)
    }

    private fun BookmarkNode.withLocalizedTitles(): BookmarkNode {
        val localizedTitle = rootTitleProvider(guid) ?: title
        val localizedChildren = children?.map { it.withLocalizedTitles() }
        return if (localizedTitle != title || localizedChildren != children) {
            copy(title = localizedTitle, children = localizedChildren)
        } else {
            this
        }
    }

    private fun sortChildren(
        parentGuid: String,
        children: List<BookmarkNode>,
        sort: BookmarkSortOrder,
    ): List<BookmarkNode> {
        if (parentGuid == browseRootGuid) {
            return children.sortedBy { node ->
                val idx = BUILT_IN_CHILD_ORDER.indexOf(node.guid)
                if (idx < 0) Int.MAX_VALUE else idx
            }
        }
        return when (sort) {
            BookmarkSortOrder.BOOKMARK_SORT_NEWEST -> children.sortedByDescending { it.dateAdded }
            BookmarkSortOrder.BOOKMARK_SORT_OLDEST -> children.sortedBy { it.dateAdded }
            BookmarkSortOrder.BOOKMARK_SORT_MODIFIED ->
                children.sortedByDescending { maxOf(it.lastModified, it.dateAdded) }
            BookmarkSortOrder.BOOKMARK_SORT_ACCESSED ->
                children.sortedByDescending { accessStore.lastAccessed(it.guid) }
            BookmarkSortOrder.BOOKMARK_SORT_CUSTOM ->
                children.sortedWith(CUSTOM_ORDER_COMPARATOR)
            else -> children.sortedWith(
                compareBy<BookmarkNode> {
                    (it.title?.ifBlank { null } ?: it.url.orEmpty()).lowercase(Locale.getDefault())
                }.thenBy { it.guid },
            )
        }
    }

    companion object {
        val BROWSE_ROOT_GUID: String = BookmarkRoot.Root.id
        val DEFAULT_INSERT_PARENT_GUID: String = BookmarkRoot.Mobile.id
        val BUILT_IN_ROOT_GUIDS: Set<String> = BookmarkRoot.entries.mapTo(linkedSetOf()) { it.id }

        private val BUILT_IN_CHILD_ORDER = listOf(
            BookmarkRoot.Mobile.id,
            BookmarkRoot.Toolbar.id,
            BookmarkRoot.Menu.id,
            BookmarkRoot.Unfiled.id,
        )

        private val CUSTOM_ORDER_COMPARATOR = compareBy<BookmarkNode> { it.position == null }
            .thenBy { it.position ?: UInt.MAX_VALUE }
            .thenBy { it.dateAdded }
            .thenBy { it.guid }

        fun isBuiltInRootGuid(guid: String): Boolean = guid in BUILT_IN_ROOT_GUIDS

        fun localizedRootTitle(context: Context, guid: String): String? = when (guid) {
            BookmarkRoot.Root.id -> context.getString(R.string.bookmarks)
            BookmarkRoot.Mobile.id -> context.getString(R.string.bookmarks_root_mobile)
            BookmarkRoot.Toolbar.id -> context.getString(R.string.bookmarks_root_toolbar)
            BookmarkRoot.Menu.id -> context.getString(R.string.bookmarks_root_menu)
            BookmarkRoot.Unfiled.id -> context.getString(R.string.bookmarks_root_unfiled)
            else -> null
        }
    }
}
