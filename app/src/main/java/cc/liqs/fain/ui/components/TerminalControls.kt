package cc.liqs.fain.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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

/**
 * Порт комбобокса настроек: триггер и выпадающее меню в терминальном стиле
 * приложения (плоская панель с рамкой, моноширинный шрифт, маркер выбора).
 */
@Composable
fun <T> TermCombobox(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalFainColors.current
    val density = LocalDensity.current
    var expanded by remember { mutableStateOf(false) }
    var triggerWidthPx by remember { mutableIntStateOf(0) }
    val selectedLabel = options.firstOrNull { it.first == selected }?.second ?: selected.toString()

    Column(modifier = modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { triggerWidthPx = it.width }
                    .background(colors.analysisBg)
                    .border(1.dp, if (expanded) colors.textDim else colors.borderSubtle)
                    .clickable { expanded = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    color = colors.textDim,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp,
                    maxLines = 1,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = selectedLabel,
                    color = colors.textMain,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.width(with(density) { triggerWidthPx.toDp() }),
                shape = RectangleShape,
                containerColor = colors.analysisBg,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, colors.borderSubtle),
            ) {
                options.forEach { (value, text) ->
                    val isSelected = value == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) colors.borderSubtle else Color.Transparent)
                            .clickable {
                                expanded = false
                                onSelect(value)
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isSelected) "›" else " ",
                            color = colors.textMain,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            modifier = Modifier.width(14.dp),
                        )
                        Text(
                            text = text,
                            color = if (isSelected) colors.textMain else colors.textMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            letterSpacing = 0.8.sp,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Терминальный ползунок в стиле приложения: тонкая линия-трек,
 * заливка до значения и квадратный бегунок. Тап и перетаскивание.
 */
@Composable
fun TermSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
) {
    val colors = LocalFainColors.current
    var widthPx by remember { mutableIntStateOf(0) }
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    fun update(x: Float) {
        if (widthPx <= 0) return
        val raw = (x / widthPx).coerceIn(0f, 1f)
        val next = if (steps > 0) {
            val step = span / (steps + 1)
            val stepped = ((raw * span) / step).toInt() * step + valueRange.start
            if (stepped > valueRange.endInclusive) valueRange.endInclusive else stepped
        } else {
            valueRange.start + raw * span
        }
        onValueChange(next.coerceIn(valueRange.start, valueRange.endInclusive))
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(valueRange, steps) { detectTapGestures { update(it.x) } }
            .pointerInput(valueRange, steps) {
                detectDragGestures { change, _ ->
                    change.consume()
                    update(change.position.x)
                }
            },
    ) {
        val centerY = size.height / 2f
        val trackHeight = 2.dp.toPx()
        drawRect(
            color = colors.borderSubtle,
            topLeft = Offset(0f, centerY - trackHeight / 2f),
            size = Size(size.width, trackHeight),
        )
        drawRect(
            color = colors.textMain,
            topLeft = Offset(0f, centerY - trackHeight / 2f),
            size = Size(size.width * fraction, trackHeight),
        )
        val thumb = 12.dp.toPx()
        val thumbTopLeft = Offset(size.width * fraction - thumb / 2f, centerY - thumb / 2f)
        drawRect(color = colors.textMain, topLeft = thumbTopLeft, size = Size(thumb, thumb))
        drawRect(
            color = colors.background,
            topLeft = thumbTopLeft,
            size = Size(thumb, thumb),
            style = Stroke(2.dp.toPx()),
        )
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
