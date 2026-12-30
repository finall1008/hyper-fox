package org.midorinext.android.storage.bookmarks

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mozilla.appservices.places.BookmarkRoot
import mozilla.components.concept.storage.BookmarkInfo
import mozilla.components.concept.storage.BookmarkNode
import mozilla.components.concept.storage.BookmarkNodeType
import mozilla.components.concept.storage.BookmarksStorage
import mozilla.components.concept.storage.bookmarks.InsertableBookmarkTreeRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarksRepositoryRootProtectionTest {
    private val fakeStorage = FakeBookmarksStorage()
    private val repository = BookmarksRepository(
        storage = fakeStorage,
        rootTitleProvider = { guid ->
            when (guid) {
                BookmarkRoot.Root.id -> "Bookmarks"
                BookmarkRoot.Mobile.id -> "Mobile Bookmarks"
                BookmarkRoot.Toolbar.id -> "Bookmarks Toolbar"
                BookmarkRoot.Menu.id -> "Bookmarks Menu"
                BookmarkRoot.Unfiled.id -> "Other Bookmarks"
                else -> null
            }
        },
        accessStore = InMemoryBookmarkAccessStore(),
    )

    @Test
    fun browseRootAndDefaultInsertParentAreDistinct() {
        assertEquals(BookmarkRoot.Root.id, repository.browseRootGuid)
        assertEquals(BookmarkRoot.Mobile.id, repository.defaultInsertParentGuid)
        assertEquals(BookmarkRoot.Mobile.id, repository.resolveInsertParentGuid(null))
        assertEquals(BookmarkRoot.Mobile.id, repository.resolveInsertParentGuid(""))
        assertEquals(BookmarkRoot.Mobile.id, repository.resolveInsertParentGuid(BookmarkRoot.Root.id))
        assertEquals(BookmarkRoot.Toolbar.id, repository.resolveInsertParentGuid(BookmarkRoot.Toolbar.id))
    }

    @Test
    fun allFiveBuiltInRootsCannotBeDeletedRenamedMovedOrReordered() = runBlocking {
        for (root in BookmarkRoot.entries) {
            assertTrue("Expected built-in root: ${root.id}", repository.isBuiltInRoot(root.id))
            assertTrue("deleteNode must fail for ${root.id}", repository.deleteNode(root.id).isFailure)
            assertTrue(
                "rename must fail for ${root.id}",
                repository.updateNode(
                    root.id,
                    BookmarkInfo(parentGuid = null, position = null, title = "Hacked", url = null),
                ).isFailure,
            )
            assertTrue(
                "move must fail for ${root.id}",
                repository.updateNode(
                    root.id,
                    BookmarkInfo(parentGuid = BookmarkRoot.Mobile.id, position = 0u, title = null, url = null),
                ).isFailure,
            )
            repository.reorderBookmark(root.id, -1)
            repository.reorderBookmark(root.id, 1)
        }
        assertTrue(fakeStorage.deletedGuids.isEmpty())
        assertTrue(fakeStorage.updatedGuids.isEmpty())
    }

    @Test
    fun userBookmarksCannotMoveDirectlyIntoLogicalRootAndInsertsTargetMobileRoot() = runBlocking {
        val guid = repository.addItem(
            parentGuid = BookmarkRoot.Root.id,
            url = "https://example.org",
            title = "Example",
            position = null,
        ).getOrThrow()

        assertFalse(repository.isBuiltInRoot(guid))
        assertEquals(BookmarkRoot.Mobile.id, fakeStorage.nodes[guid]?.parentGuid)
        assertTrue(repository.isUrlBookmarkedFlow("https://example.org").first())

        val moveIntoRoot = repository.updateNode(
            guid,
            BookmarkInfo(parentGuid = BookmarkRoot.Root.id, position = null, title = null, url = null),
        )
        assertTrue(moveIntoRoot.isFailure)

        val folderGuid = repository.addFolder(BookmarkRoot.Root.id, "Reading", null).getOrThrow()
        assertEquals(BookmarkRoot.Mobile.id, fakeStorage.nodes[folderGuid]?.parentGuid)

        repository.deleteBookmarksByUrl("https://example.org")
        assertFalse(repository.isUrlBookmarkedFlow("https://example.org").first())
    }

    @Test
    fun rootTreeReturnsLocalizedBuiltInTitles() = runBlocking {
        val tree = repository.getTree(BookmarkRoot.Root.id, recursive = false).getOrThrow()!!
        assertEquals("Bookmarks", tree.title)
        val childTitles = tree.children.orEmpty().associate { it.guid to it.title }
        assertEquals("Mobile Bookmarks", childTitles[BookmarkRoot.Mobile.id])
        assertEquals("Bookmarks Toolbar", childTitles[BookmarkRoot.Toolbar.id])
        assertEquals("Bookmarks Menu", childTitles[BookmarkRoot.Menu.id])
        assertEquals("Other Bookmarks", childTitles[BookmarkRoot.Unfiled.id])
    }

    private class FakeBookmarksStorage : BookmarksStorage {
        val nodes = linkedMapOf<String, BookmarkNode>()
        val deletedGuids = mutableListOf<String>()
        val updatedGuids = mutableListOf<String>()
        private var nextId = 1

        init {
            nodes[BookmarkRoot.Root.id] = folder(BookmarkRoot.Root.id, null, "root")
            listOf(
                BookmarkRoot.Menu.id to "menu",
                BookmarkRoot.Toolbar.id to "toolbar",
                BookmarkRoot.Unfiled.id to "unfiled",
                BookmarkRoot.Mobile.id to "mobile",
            ).forEachIndexed { idx, (id, title) ->
                nodes[id] = folder(id, BookmarkRoot.Root.id, title, idx.toUInt())
            }
        }

        private fun folder(guid: String, parentGuid: String?, title: String, position: UInt? = null) =
            BookmarkNode(
                type = BookmarkNodeType.FOLDER,
                guid = guid,
                parentGuid = parentGuid,
                position = position,
                title = title,
                url = null,
                dateAdded = 0L,
                lastModified = 0L,
                children = null,
            )

        override suspend fun warmUp() = Unit

        override suspend fun getTree(guid: String, recursive: Boolean): Result<BookmarkNode?> {
            val node = nodes[guid] ?: return Result.success(null)
            val children = nodes.values.filter { it.parentGuid == guid }
            return Result.success(node.copy(children = children))
        }

        override suspend fun getBookmark(guid: String): Result<BookmarkNode?> =
            Result.success(nodes[guid])

        override suspend fun getBookmarksWithUrl(url: String): Result<List<BookmarkNode>> =
            Result.success(nodes.values.filter { it.url == url })

        override suspend fun searchBookmarks(query: String, limit: Int): Result<List<BookmarkNode>> =
            Result.success(
                nodes.values.filter {
                    it.title?.contains(query, ignoreCase = true) == true ||
                        it.url?.contains(query, ignoreCase = true) == true
                }.take(limit),
            )

        override suspend fun getRecentBookmarks(limit: Int, maxAge: Long?): Result<List<BookmarkNode>> =
            Result.success(nodes.values.filter { it.type == BookmarkNodeType.ITEM }.take(limit))

        override suspend fun addItem(
            parentGuid: String,
            url: String,
            title: String,
            position: UInt?,
        ): Result<String> {
            val guid = "item-${nextId++}"
            nodes[guid] = BookmarkNode(
                type = BookmarkNodeType.ITEM,
                guid = guid,
                parentGuid = parentGuid,
                position = position,
                title = title,
                url = url,
                dateAdded = System.currentTimeMillis(),
                lastModified = System.currentTimeMillis(),
                children = null,
            )
            return Result.success(guid)
        }

        override suspend fun addFolder(parentGuid: String, title: String, position: UInt?): Result<String> {
            val guid = "folder-${nextId++}"
            nodes[guid] = folder(guid, parentGuid, title, position)
            return Result.success(guid)
        }

        override suspend fun addSeparator(parentGuid: String, position: UInt?): Result<String> {
            val guid = "sep-${nextId++}"
            nodes[guid] = BookmarkNode(
                type = BookmarkNodeType.SEPARATOR,
                guid = guid,
                parentGuid = parentGuid,
                position = position,
                title = null,
                url = null,
                dateAdded = System.currentTimeMillis(),
                lastModified = System.currentTimeMillis(),
                children = null,
            )
            return Result.success(guid)
        }

        override suspend fun updateNode(guid: String, info: BookmarkInfo): Result<Unit> {
            updatedGuids += guid
            val existing = nodes[guid] ?: return Result.failure(IllegalArgumentException("missing"))
            nodes[guid] = existing.copy(
                parentGuid = info.parentGuid ?: existing.parentGuid,
                position = info.position ?: existing.position,
                title = info.title ?: existing.title,
                url = info.url ?: existing.url,
            )
            return Result.success(Unit)
        }

        override suspend fun deleteNode(guid: String): Result<Boolean> {
            deletedGuids += guid
            return Result.success(nodes.remove(guid) != null)
        }

        override suspend fun insertTree(tree: InsertableBookmarkTreeRoot): Result<String> =
            Result.success("tree-${nextId++}")

        override suspend fun countBookmarksInTrees(guids: List<String>): UInt = 0u

        override suspend fun runMaintenance(dbSizeLimit: UInt) = Unit
    }
}
