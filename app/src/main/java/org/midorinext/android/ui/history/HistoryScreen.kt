package org.midorinext.android.ui.history

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.aritxonly.teak.common.chrome.TeakTopGlassButton
import org.midorinext.android.R
import org.midorinext.android.ui.widgets.EmptyPagePlaceholder
import org.midorinext.android.ui.widgets.HyperListPage
import org.midorinext.android.ui.widgets.YesNoDialog
import org.midorinext.android.ui.widgets.rememberHyperBackAction
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun HistoryScreen(
    historyViewModel: HistoryViewModel = hiltViewModel(),
    onClose: () -> Unit,
) {
    val lazyListState = rememberLazyListState()
    var showDeleteAllConfirmation by remember { mutableStateOf(false) }
    val backAction = rememberHyperBackAction()
    val colors = MiuixTheme.colorScheme

    val visits = historyViewModel.historyItems.collectAsLazyPagingItems()
    val visitsEmpty = visits.itemCount == 0 &&
        visits.loadState.append != LoadState.Loading &&
        visits.loadState.prepend != LoadState.Loading &&
        visits.loadState.refresh != LoadState.Loading

    val todayString = stringResource(id = R.string.history_today)
    val yesterdayString = stringResource(id = R.string.history_yesterday)

    HyperListPage(
        title = stringResource(id = R.string.history),
        subtitle = stringResource(id = R.string.hyperfox_history_subtitle),
        onBack = backAction,
        listState = lazyListState,
        actions = {
            if (!visitsEmpty) {
                TeakTopGlassButton(onClick = { showDeleteAllConfirmation = true }) {
                    Icon(
                        painter = painterResource(id = R.drawable.icons_trash),
                        contentDescription = stringResource(id = R.string.hyperfox_history_clear_all),
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
    ) {
        if (visitsEmpty) {
            item(key = "history_empty") {
                EmptyPagePlaceholder(
                    icon = R.drawable.icons_history,
                    title = stringResource(id = R.string.history_empty_title),
                    subtitle = stringResource(id = R.string.history_empty_message),
                )
            }
        } else {
            item(key = "history_top_gap") {
                Spacer(Modifier.height(6.dp))
            }
            historyListItems(
                visits = visits,
                historyViewModel = historyViewModel,
                todayString = todayString,
                yesterdayString = yesterdayString,
                onItemSelected = { visit, private ->
                    historyViewModel.openNewTab.invoke(url = visit.url, selectTab = true, private = private)
                    onClose()
                },
            )
        }
    }

    if (showDeleteAllConfirmation) {
        YesNoDialog(
            onDismissRequest = { showDeleteAllConfirmation = false },
            title = stringResource(id = R.string.history_clear_all_confirm_title),
            description = stringResource(id = R.string.history_clear_all_confirm_message),
            yesText = stringResource(id = R.string.history_clear_all_confirm_ok),
            onYes = {
                historyViewModel.deleteAllHistory()
                showDeleteAllConfirmation = false
            },
            onNo = { showDeleteAllConfirmation = false },
        )
    }
}
