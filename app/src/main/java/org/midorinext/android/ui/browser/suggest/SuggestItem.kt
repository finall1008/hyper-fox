package org.midorinext.android.ui.browser.suggest

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import mozilla.components.browser.icons.BrowserIcons
import mozilla.components.concept.storage.BookmarksStorage
import mozilla.components.concept.storage.HistoryStorage
import org.midorinext.android.R
import org.midorinext.android.ext.toCleanUrl
import org.midorinext.android.preferences.app.ToolbarPosition
import org.midorinext.android.suggest.Suggestion
import org.midorinext.android.suggest.providers.ClipboardProvider
import org.midorinext.android.suggest.providers.DomainProvider
import org.midorinext.android.suggest.providers.MidoriSuggestProvider
import org.midorinext.android.suggest.providers.SessionTabsProvider
import org.midorinext.android.ui.widgets.Dropdown
import org.midorinext.android.ui.widgets.UrlIcon
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val SuggestIconShape = TeakContinuousCornerShape(10.dp)

fun <T> IntRange.toAnnotatedStringRange(item: T): AnnotatedString.Range<T> =
    AnnotatedString.Range(item, this.first, this.last + 1)

@Composable
internal fun String.toSuggestAnnotatedString(
    search: String,
): AnnotatedString {
    val color = MiuixTheme.colorScheme.onSurface
    return AnnotatedString(
        text = this,
        spanStyles = Regex(search, setOf(RegexOption.IGNORE_CASE, RegexOption.LITERAL))
            .find(input = this)?.let {
                listOf(
                    it.range.toAnnotatedStringRange(
                        SpanStyle(
                            color = color.copy(alpha = 0.72f),
                            fontWeight = FontWeight.Normal,
                        ),
                    ),
                )
            } ?: emptyList(),
    )
}

@Composable
fun SuggestItem(
    suggestion: Suggestion,
    toolbarPosition: ToolbarPosition,
    browserIcons: BrowserIcons,
    onSetTextClicked: (text: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClipboardSuggestionContent by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme

    WebsiteRow(
        title = if (suggestion.provider is ClipboardProvider) {
            stringResource(R.string.browser_suggest_clipboard_text)
        } else {
            when (suggestion) {
                is Suggestion.SearchSuggestion -> suggestion.text
                is Suggestion.BrandSuggestion -> suggestion.title
                is Suggestion.OpenTabSuggestion -> suggestion.title ?: ""
                is Suggestion.SelectTabSuggestion -> suggestion.title
            }
        },
        subtitle = if (suggestion.provider is ClipboardProvider) {
            if (showClipboardSuggestionContent) {
                when (suggestion) {
                    is Suggestion.SearchSuggestion -> suggestion.text
                    is Suggestion.OpenTabSuggestion -> suggestion.url
                    else -> null
                }
            } else null
        } else {
            when (suggestion) {
                is Suggestion.SearchSuggestion, is Suggestion.BrandSuggestion -> null
                is Suggestion.OpenTabSuggestion -> suggestion.url
                is Suggestion.SelectTabSuggestion -> stringResource(id = R.string.browser_go_to_tab)
            }
        },
        leading = {
            when (suggestion.provider) {
                is ClipboardProvider -> SuggestIcon(R.drawable.icons_paste)
                is MidoriSuggestProvider -> {
                    if (suggestion is Suggestion.SearchSuggestion) {
                        SuggestIcon(R.drawable.icons_search)
                    } else if (suggestion is Suggestion.BrandSuggestion) {
                        suggestion.faviconUrl?.let {
                            AsyncImage(
                                model = it,
                                contentDescription = null,
                                placeholder = painterResource(R.drawable.icons_search),
                                error = painterResource(R.drawable.icons_search),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(SuggestIconShape),
                            )
                        } ?: SuggestIcon(R.drawable.icons_search)
                    }
                }
                is DomainProvider -> SuggestIcon(R.drawable.icons_internet)
                is BookmarksStorage ->
                    SuggestUrlIcon(
                        browserIcons = browserIcons,
                        url = (suggestion as Suggestion.OpenTabSuggestion).url,
                        miniature = R.drawable.icons_bookmark,
                    )
                is HistoryStorage ->
                    SuggestUrlIcon(
                        browserIcons = browserIcons,
                        url = (suggestion as Suggestion.OpenTabSuggestion).url,
                        miniature = R.drawable.icons_history,
                    )
                is SessionTabsProvider ->
                    SuggestUrlIcon(
                        browserIcons = browserIcons,
                        url = (suggestion as Suggestion.SelectTabSuggestion).url,
                        miniature = R.drawable.icons_checkbox_unchecked,
                    )
                else -> SuggestIcon(R.drawable.icons_search)
            }
        },
        trailing = {
            if (suggestion.provider is ClipboardProvider) {
                Icon(
                    painter = painterResource(
                        id = if (showClipboardSuggestionContent) R.drawable.icons_eye_off else R.drawable.icons_eye,
                    ),
                    contentDescription = if (showClipboardSuggestionContent) "Hide" else "Show",
                    tint = colors.onSurfaceVariantSummary,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable { showClipboardSuggestionContent = !showClipboardSuggestionContent },
                )
            } else {
                when (suggestion) {
                    is Suggestion.OpenTabSuggestion -> {
                        Box(modifier = Modifier.size(22.dp))
                    }

                    is Suggestion.BrandSuggestion -> {
                        Box {
                            var showInformationPopup by remember { mutableStateOf(false) }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clickable { showInformationPopup = true }
                                    .padding(start = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.browser_brand_suggest_ad),
                                    fontSize = 12.sp,
                                    color = colors.onSurfaceVariantSummary,
                                )
                                Icon(
                                    painterResource(id = R.drawable.icons_information),
                                    contentDescription = "information",
                                    tint = colors.onSurfaceVariantSummary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Dropdown(
                                expanded = showInformationPopup,
                                onDismissRequest = { showInformationPopup = false },
                                focusable = false,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .sizeIn(maxWidth = 200.dp),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.browser_brand_suggest_information,
                                        suggestion.brand,
                                        suggestion.domain,
                                    ),
                                    fontSize = 13.5.sp,
                                    color = colors.onSurface,
                                )
                            }
                        }
                    }

                    else -> {
                        Icon(
                            painter = painterResource(
                                id = if (suggestion is Suggestion.SearchSuggestion) {
                                    when (toolbarPosition) {
                                        ToolbarPosition.TOP -> R.drawable.icons_arrow_backward_up
                                        else -> R.drawable.icons_arrow_backward_down
                                    }
                                } else {
                                    R.drawable.icons_arrow_tab
                                },
                            ),
                            contentDescription = "Go",
                            tint = colors.onSurfaceVariantSummary,
                            modifier = Modifier
                                .size(22.dp)
                                .then(
                                    if (suggestion is Suggestion.SearchSuggestion) {
                                        Modifier.clickable { onSetTextClicked(suggestion.text) }
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    }
                }
            }
        },
        highlight = suggestion.search,
        maxTitleLines = if (suggestion is Suggestion.BrandSuggestion) 2 else 1,
        modifier = modifier,
    )
}

@Composable
fun RecentSearchSuggestionItem(
    search: String,
    toolbarPosition: ToolbarPosition,
    onSetTextClicked: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    WebsiteRow(
        title = search,
        leading = {
            SuggestIcon(R.drawable.icons_history)
        },
        trailing = {
            Icon(
                painter = painterResource(
                    when (toolbarPosition) {
                        ToolbarPosition.TOP -> R.drawable.icons_arrow_backward_up
                        else -> R.drawable.icons_arrow_backward_down
                    },
                ),
                contentDescription = null,
                tint = colors.onSurfaceVariantSummary,
                modifier = Modifier
                    .size(44.dp)
                    .clickable { onSetTextClicked(search) }
                    .padding(11.dp),
            )
        },
        modifier = modifier,
    )
}

@Composable
fun WebsiteRow(
    title: String?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
    highlight: String? = null,
    maxTitleLines: Int = 1,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        leading()

        Column(modifier = Modifier.weight(2f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = highlight?.let {
                    title?.toSuggestAnnotatedString(it)
                } ?: AnnotatedString(title ?: ""),
                fontSize = 15.sp,
                color = colors.onSurface,
                fontWeight = if (highlight != null) FontWeight.Medium else FontWeight.Normal,
                lineHeight = 20.sp,
                maxLines = maxTitleLines,
                overflow = TextOverflow.Ellipsis,
            )

            subtitle?.let {
                Text(
                    text = it.toCleanUrl(),
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }

        trailing()
    }
}

@Composable
fun WebsiteRowWithIcon(
    title: String?,
    url: String,
    browserIcons: BrowserIcons,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    WebsiteRow(
        title = title,
        subtitle = url,
        modifier = modifier,
        trailing = trailing,
        leading = {
            UrlIcon(
                browserIcons = browserIcons,
                url = url,
                modifier = Modifier
                    .size(34.dp)
                    .clip(SuggestIconShape),
            )
        },
    )
}

@Composable
fun SuggestIcon(
    @DrawableRes icon: Int,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(SuggestIconShape)
            .background(colors.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = "Suggest icon",
            tint = colors.onSurfaceVariantSummary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun SuggestUrlIcon(
    browserIcons: BrowserIcons,
    url: String?,
    @DrawableRes miniature: Int,
) {
    val colors = MiuixTheme.colorScheme
    Box(modifier = Modifier.size(34.dp)) {
        UrlIcon(
            browserIcons = browserIcons,
            url = url,
            modifier = Modifier
                .size(34.dp)
                .clip(SuggestIconShape),
        )
        Icon(
            painter = painterResource(id = miniature),
            contentDescription = "miniature",
            tint = colors.onSurfaceVariantSummary,
            modifier = Modifier
                .size(16.dp)
                .align(Alignment.BottomEnd)
                .offset(3.dp, 3.dp)
                .background(colors.surfaceContainer, CircleShape)
                .padding(2.dp),
        )
    }
}
