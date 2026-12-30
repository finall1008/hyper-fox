package org.midorinext.android.ui.history

import android.content.ClipData
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.aritxonly.teak.common.chrome.TeakLoadingRow
import mozilla.components.concept.storage.VisitInfo
import mozilla.components.feature.contextmenu.R as mozacR
import org.midorinext.android.R
import org.midorinext.android.diagnostics.ScenarioMetrics
import org.midorinext.android.ui.widgets.HyperSectionLabel
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryList(
    visits: LazyPagingItems<HistoryRow>,
    historyViewModel: HistoryViewModel,
    onItemSelected: (visit: VisitInfo, private: Boolean) -> Unit,
    lazyListState: LazyListState = rememberLazyListState(),
) {
    val todayString = stringResource(id = R.string.history_today)
    val yesterdayString = stringResource(id = R.string.history_yesterday)

    LazyColumn(
        state = lazyListState,
        modifier = Modifier.fillMaxSize(),
    ) {
        historyListItems(
            visits = visits,
            historyViewModel = historyViewModel,
            todayString = todayString,
            yesterdayString = yesterdayString,
            onItemSelected = onItemSelected,
        )
    }
}

internal fun historyRowKey(index: Int, row: HistoryRow?): Any = when (row) {
    is HistoryRow.DateHeader -> "date-$index-${row.date}"
    is HistoryRow.Entry -> "visit-$index-${row.visit.visitTime}-${row.visit.url}"
    null -> "placeholder-$index"
}

@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.historyListItems(
    visits: LazyPagingItems<HistoryRow>,
    historyViewModel: HistoryViewModel,
    todayString: String,
    yesterdayString: String,
    onItemSelected: (visit: VisitInfo, private: Boolean) -> Unit,
) {
    items(
        count = visits.itemCount,
        key = { index -> historyRowKey(index, visits.peek(index)) },
        contentType = { index -> if (visits.peek(index) is HistoryRow.DateHeader) 0 else 1 },
    ) { index ->
        val retainedRows = visits.itemCount
        SideEffect {
            ScenarioMetrics.rows(ScenarioMetrics.Rows.HISTORY, retainedRows)
        }
        when (val row = visits[index]) {
            is HistoryRow.DateHeader -> {
                val today = LocalDate.now()
                val dateString = when (row.date) {
                    today -> todayString
                    today.minusDays(1) -> yesterdayString
                    else -> "${row.date.year}-${row.date.monthValue.toString().padStart(2, '0')}-${row.date.dayOfMonth.toString().padStart(2, '0')}"
                }
                HyperSectionLabel(text = dateString)
            }
            is HistoryRow.Entry -> {
                val item = row.visit
                val clipboard = LocalClipboard.current.nativeClipboard
                HistoryItem(
                    visit = item,
                    browserIcons = historyViewModel.browserIcons,
                    onItemSelected = onItemSelected,
                    menuItems = listOf(
                        MenuItem(
                            title = stringResource(mozacR.string.mozac_feature_contextmenu_open_link_in_new_tab),
                            icon = R.drawable.icons_add_tab,
                        ) {
                            onItemSelected(item, false)
                        },
                        MenuItem(
                            title = stringResource(mozacR.string.mozac_feature_contextmenu_open_link_in_private_tab),
                            icon = R.drawable.icons_privacy_mask,
                        ) {
                            onItemSelected(item, true)
                        },
                        MenuItem(
                            title = stringResource(mozacR.string.mozac_feature_contextmenu_copy_link),
                            icon = R.drawable.icons_paste,
                        ) {
                            clipboard.setPrimaryClip(ClipData.newRawUri(item.url, item.url.toUri()))
                        },
                        MenuItem(
                            title = stringResource(R.string.delete),
                            icon = R.drawable.icons_trash,
                            danger = true,
                        ) {
                            historyViewModel.deleteUrlFromHistory(item.url)
                        },
                    ),
                    modifier = Modifier.animateItem(),
                )
                Spacer(Modifier.height(8.dp))
            }
            null -> Unit
        }
    }

    if (visits.loadState.append == LoadState.Loading) {
        item(key = "history_loading_more") {
            TeakLoadingRow(verticalPadding = 20.dp)
        }
    }
}
