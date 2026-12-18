package cc.liqs.fain.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.liqs.fain.R
import cc.liqs.fain.data.model.NewsItem
import cc.liqs.fain.ui.i18n.Strings
import cc.liqs.fain.ui.theme.LocalFainColors
import cc.liqs.fain.ui.theme.LocalFainFontFamily

/**
 * Порт карточки .news-item: тег → заголовок (раскрывает ИИ-анализ) →
 * описание (клик = прочитано и скрыть) → ссылка «источник».
 */
@Composable
fun NewsCard(
    item: NewsItem,
    strings: Strings,
    analysisOpen: Boolean,
    isBookmarked: Boolean,
    onToggleAnalysis: () -> Unit,
    onMarkRead: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenSource: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalFainColors.current

    Column(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 20.dp)) {
            item.tag?.takeIf { it.isNotBlank() }?.let { tag ->
                Text(
                    text = strings.tagLabel(tag),
                    color = colors.textDim,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            Text(
                text = item.displayTitle,
                color = colors.textMain,
                fontFamily = LocalFainFontFamily.current,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 22.sp,
                textDecoration = if (analysisOpen) TextDecoration.Underline else TextDecoration.None,
                modifier = Modifier.clickable(onClick = onToggleAnalysis),
            )

            AnimatedVisibility(
                visible = analysisOpen,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp)
                        .background(colors.analysisBg)
                        .drawBehind {
                            drawRect(
                                color = colors.textMain,
                                size = Size(2.dp.toPx(), size.height),
                            )
                        }
                        .padding(start = 14.dp, top = 12.dp, end = 14.dp, bottom = 12.dp),
                ) {
                    Column {
                        Text(
                            text = strings.aiAnalysis.uppercase(),
                            color = colors.textDim,
                            fontFamily = LocalFainFontFamily.current,
                            fontSize = 10.sp,
                            letterSpacing = 1.5.sp,
                        )
                        Text(
                            text = item.analysis?.takeIf { it.isNotBlank() } ?: strings.analysisUnavailable,
                            color = colors.analysisText,
                            fontFamily = LocalFainFontFamily.current,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            Text(
                text = item.displaySummary,
                color = colors.textMuted,
                fontFamily = LocalFainFontFamily.current,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clickable(onClick = onMarkRead),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.share,
                    color = colors.textDim,
                    fontFamily = LocalFainFontFamily.current,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.clickable(onClick = onShare),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(
                            if (isBookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark_outline
                        ),
                        contentDescription = strings.bookmarkAction,
                        tint = if (isBookmarked) colors.textMain else colors.textDim,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onToggleBookmark)
                            .padding(end = 8.dp),
                    )
                    Text(
                        text = strings.source,
                        color = colors.textDim,
                        fontFamily = LocalFainFontFamily.current,
                        fontSize = 11.sp,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.clickable(onClick = onOpenSource),
                    )
                }
            }
        }
        HorizontalDivider(color = colors.borderSubtle)
    }
}
