package cc.liqs.fain.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.liqs.fain.R
import cc.liqs.fain.ui.theme.LocalFainColors

/**
 * Хедер ленты: логотип fain с анимацией вращения (2.8s, пауза в конце),
 * крупное «fain» и подзаголовок «free ai news».
 */
@Composable
fun FeedHeader(modifier: Modifier = Modifier) {
    val colors = LocalFainColors.current
    val transition = rememberInfiniteTransition(label = "logo")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 2800
                0f at 0
                360f at 2380 using CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
                360f at 2800
            }
        ),
        label = "logoRotation",
    )

    Row(
        modifier = modifier.fillMaxWidth().padding(bottom = 44.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.fain_logo),
            contentDescription = "fain logo",
            tint = colors.textMain,
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer { rotationZ = rotation },
        )
        Spacer(modifier = Modifier.size(10.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = "fain",
                color = colors.textMain,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 5.sp,
                lineHeight = 40.sp,
            )
            Text(
                text = "free ai news",
                color = colors.textDim,
                fontSize = 13.sp,
                letterSpacing = 4.sp,
                modifier = Modifier.padding(top = 5.dp),
            )
        }
    }
}

/** Футер ленты: GitHub-ссылка и «обновлено: <относительное время>». */
@Composable
fun FeedFooter(
    updatedLabel: String,
    updatedText: String?,
    onOpenGithub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalFainColors.current
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 64.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_github),
            contentDescription = "GitHub fain",
            tint = colors.textDim,
            modifier = Modifier.size(26.dp).clickable(onClick = onOpenGithub),
        )
        if (updatedText != null) {
            Text(
                text = "$updatedLabel $updatedText",
                color = colors.textDim,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 0.5.sp,
            )
        }
    }
}
