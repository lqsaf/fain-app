package cc.liqs.fain.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.liqs.fain.domain.AsciiWaves
import cc.liqs.fain.ui.theme.LocalFainColors
import kotlin.math.max

/**
 * Боковые ASCII-волны на широких экранах (в вебе скрыты при ширине ≤ 1120px).
 * Кадр обновляется не чаще раза в ~55 мс, как в оригинале.
 */
@Composable
fun AsciiWavesOverlay(enabled: Boolean, modifier: Modifier = Modifier) {
    if (!enabled) return
    val colors = LocalFainColors.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth <= 1120.dp) return@BoxWithConstraints

        val rows = max(30, (maxHeight.value / 13).toInt())
        var frame by remember { mutableLongStateOf(0L) }

        LaunchedEffect(rows) {
            var lastFrame = 0L
            while (true) {
                withFrameMillis { now ->
                    if (now - lastFrame >= 55) {
                        lastFrame = now
                        frame++
                    }
                }
            }
        }

        val phase = AsciiWaves.phaseAt(System.currentTimeMillis())
        val leftText = remember(frame, rows) { AsciiWaves.generate(rows, phase, rightSide = false) }
        val rightText = remember(frame, rows) { AsciiWaves.generate(rows, phase, rightSide = true) }

        Box(modifier = Modifier.fillMaxSize()) {
            Text(
                text = leftText,
                color = colors.asciiColor,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp),
            )
            Text(
                text = rightText,
                color = colors.asciiColor,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp),
            )
        }
    }
}
