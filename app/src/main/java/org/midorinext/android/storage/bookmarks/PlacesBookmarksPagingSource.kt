package org.midorinext.android.storage.bookmarks

import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

internal class PlacesBookmarksPagingSource<T : Any>(
    registerInvalidator: (() -> Unit) -> Unit,
    unregisterInvalidator: (() -> Unit) -> Unit,
    private val loadAll: suspend () -> List<T>,
) : PagingSource<Int, T>() {
    private val registered = AtomicBoolean(true)
    private val invalidator: () -> Unit = { invalidate() }

    init {
        registerInvalidator(invalidator)
        registerInvalidatedCallback {
            if (registered.compareAndSet(true, false)) {
                unregisterInvalidator(invalidator)
            }
        }
    }

    override fun getRefreshKey(state: PagingState<Int, T>): Int? =
        state.anchorPosition?.let { anchor ->
            state.closestPageToPosition(anchor)?.let { page ->
                ((page.prevKey ?: 0) + page.data.size / 2 - state.config.initialLoadSize / 2)
                    .coerceAtLeast(0)
            }
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, T> {
        val boundary = params.key ?: 0
        val offset = if (params is LoadParams.Prepend) {
            (boundary - params.loadSize).coerceAtLeast(0)
        } else {
            boundary
        }
        val count = if (params is LoadParams.Prepend) {
            boundary - offset
        } else {
            params.loadSize
        }
        return try {
            val all = withContext(Dispatchers.IO) { loadAll() }
            val safeStart = offset.coerceIn(0, all.size)
            val safeEnd = (safeStart + count.coerceAtLeast(0)).coerceAtMost(all.size)
            val page = all.subList(safeStart, safeEnd)
            LoadResult.Page(
                data = page,
                prevKey = safeStart.takeIf { it > 0 },
                nextKey = safeEnd.takeIf { safeEnd < all.size },
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            LoadResult.Error(error)
        }
    }
}
