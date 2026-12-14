package cc.liqs.fain.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.liqs.fain.ui.theme.LocalFainColors

/** Порт .term-btn: терминальная кнопка в квадратной рамке. */
@Composable
fun TermButton(
    text: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = LocalFainColors.current
    Box(
        modifier = modifier
            .background(if (active) colors.textMain else Color.Transparent)
            .border(1.dp, if (active) colors.textMain else colors.borderSubtle)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            color = if (active) colors.background else colors.textMuted,
            letterSpacing = 0.8.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

/** Порт комбобокса настроек: триггер + нативное выпадающее меню. */
@Composable
fun <T> TermCombobox(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalFainColors.current
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selected }?.second ?: selected.toString()

    Column(modifier = modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.analysisBg)
                    .border(1.dp, if (expanded) colors.textDim else colors.borderSubtle)
                    .clickable { expanded = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    color = colors.textDim,
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp,
                    maxLines = 1,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = selectedLabel,
                    color = colors.textMain,
                    fontSize = 13.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(colors.analysisBg),
            ) {
                options.forEach { (value, text) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = text,
                                color = if (value == selected) colors.textMain else colors.textMuted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                letterSpacing = 0.8.sp,
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(value)
                        },
                    )
                }
            }
        }
    }
}

/** Порт аккордеон-секции настроек с сохранением состояния у вызывающего. */
@Composable
fun AccordionSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalFainColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = colors.textMain,
                fontSize = 15.sp,
                letterSpacing = 2.sp,
                modifier = Modifier.weight(1f),
            )
            AccordionChevron(expanded = expanded, color = colors.textDim)
        }
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(bottom = 22.dp), content = content)
        }
        HorizontalDivider(color = colors.borderSubtle)
    }
}

@Composable
private fun AccordionChevron(expanded: Boolean, color: Color) {
    val angle by animateFloatAsState(
        targetValue = if (expanded) -135f else 45f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "chevron",
    )
    Canvas(modifier = Modifier.size(8.dp).rotate(angle)) {
        val stroke = 1.dp.toPx()
        drawLine(color, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = stroke)
        drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = stroke)
    }
}

/** Порт .status-line: центральная строка статуса ленты. */
@Composable
fun StatusLine(text: String, modifier: Modifier = Modifier) {
    val colors = LocalFainColors.current
    Text(
        text = text,
        modifier = modifier.fillMaxWidth().padding(vertical = 48.dp),
        color = colors.textDim,
        fontSize = 13.sp,
        letterSpacing = 1.sp,
        textAlign = TextAlign.Center,
    )
}
