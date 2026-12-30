package org.midorinext.android.ui.browser.suggest

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import mozilla.components.browser.icons.BrowserIcons
import mozilla.components.concept.storage.BookmarksStorage
import mozilla.components.concept.storage.HistoryStorage
import org.midorinext.android.R
import org.midorinext.android.preferences.app.ToolbarPosition
import org.midorinext.android.suggest.Suggestion
import org.midorinext.android.suggest.SuggestionProvider
import org.midorinext.android.suggest.providers.ClipboardProvider
import org.midorinext.android.suggest.providers.DomainProvider
import org.midorinext.android.suggest.providers.MidoriSuggestProvider
import org.midorinext.android.suggest.providers.SessionTabsProvider
import org.midorinext.android.suggest.providers.TrendingSuggestProvider
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val SuggestCardShape = TeakContinuousCornerShape(22.dp)

@Composable
fun Suggest(
    suggestions: Map<SuggestionProvider, List<Suggestion>>,
    onSuggestionClicked: (suggestion: Suggestion) -> Unit,
    onSetTextClicked: (text: String) -> Unit,
    toolbarPosition: ToolbarPosition,
    browserIcons: BrowserIcons,
    recentSearches: List<String> = emptyList(),
    showRecentSearches: Boolean = false,
    onRecentSearchClicked: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val cardColor = colors.surfaceContainer.copy(alpha = 0.88f)

    val providersOrdered = remember(suggestions.keys) {
        listOfNotNull(
            suggestions.keys.find { it is ClipboardProvider },
            suggestions.keys.find { it is MidoriSuggestProvider },
            suggestions.keys.find { it is TrendingSuggestProvider },
            suggestions.keys.find { it is DomainProvider },
            suggestions.keys.find { it is BookmarksStorage },
            suggestions.keys.find { it is HistoryStorage },
            suggestions.keys.find { it is SessionTabsProvider },
        )
    }

    val groupedSuggestions = remember(providersOrdered, suggestions) {
        providersOrdered.mapNotNull { provider ->
            val items = suggestions[provider].orEmpty()
            if (items.isEmpty()) null else provider to items
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showRecentSearches && recentSearches.isNotEmpty()) {
            val recent = recentSearches.take(4)
            item(key = "recent-searches-card") {
                SuggestGroupCard(
                    heading = stringResource(R.string.browser_recent_searches),
                    cardColor = cardColor,
                ) {
                    recent.forEachIndexed { index, search ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.5.dp,
                                color = colors.dividerLine,
                            )
                        }
                        RecentSearchSuggestionItem(
                            search = search,
                            toolbarPosition = toolbarPosition,
                            onSetTextClicked = onSetTextClicked,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable { onRecentSearchClicked(search) }
                                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        )
                    }
                }
            }
        }

        groupedSuggestions.forEach { (provider, items) ->
            item(key = "suggest-group-${provider::class.java.simpleName}") {
                val headingRes = when (provider) {
                    is ClipboardProvider -> R.string.hyperfox_b_suggest_section_clipboard
                    is SessionTabsProvider -> R.string.hyperfox_b_suggest_section_tabs
                    is BookmarksStorage, is HistoryStorage -> R.string.hyperfox_b_suggest_section_history
                    else -> R.string.hyperfox_b_suggest_section_results
                }
                SuggestGroupCard(
                    heading = stringResource(headingRes),
                    cardColor = cardColor,
                ) {
                    items.forEachIndexed { index, suggestion ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.5.dp,
                                color = colors.dividerLine,
                            )
                        }
                        SuggestItem(
                            suggestion = suggestion,
                            toolbarPosition = toolbarPosition,
                            browserIcons = browserIcons,
                            onSetTextClicked = onSetTextClicked,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable { onSuggestionClicked(suggestion) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestGroupCard(
    heading: String,
    cardColor: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = heading,
            color = colors.onBackgroundVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 10.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SuggestCardShape)
                .background(cardColor),
        ) {
            content()
        }
    }
}
