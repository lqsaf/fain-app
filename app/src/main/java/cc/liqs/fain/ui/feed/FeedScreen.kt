package cc.liqs.fain.ui.feed

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import cc.liqs.fain.FainServices
import cc.liqs.fain.R
import cc.liqs.fain.data.model.NewsItem
import cc.liqs.fain.domain.RelativeTime
import cc.liqs.fain.domain.TimeBuckets
import cc.liqs.fain.ui.components.AsciiWavesOverlay
import cc.liqs.fain.ui.components.FeedFooter
import cc.liqs.fain.ui.components.FeedHeader
import cc.liqs.fain.ui.components.NewsCard
import cc.liqs.fain.ui.components.StatusLine
import cc.liqs.fain.ui.theme.LocalFainColors
import cc.liqs.fain.ui.theme.LocalFainStrings
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

@Composable
fun FeedScreen(
    viewModel: FeedViewModel,
    settings: cc.liqs.fain.data.model.UserSettings,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalFainColors.current
    val strings = LocalFainStrings.current
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()
    val pullState = rememberPullToRefreshState()
    var panelVisible by remember { mutableStateOf(true) }
    var openAnalysisIds by rememberSaveable { mutableStateOf(setOf<String>()) }

    val now = remember(state.items, state.readIds) { System.currentTimeMillis() }
    val groups = remember(state.items, state.readIds, now) {
        TimeBuckets.groupUnread(state.items, state.readIds, now)
    }

    val spinTransition = rememberInfiniteTransition(label = "refreshSpin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing)),
        label = "spinAngle",
    )

    val density = LocalDensity.current
    LaunchedEffect(listState, density) {
        var lastPosition = 0
        val hideThreshold = with(density) { 48.dp.roundToPx() }
        val deltaThreshold = with(density) { 8.dp.roundToPx() }
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.distinctUntilChanged().collect { (index, offset) ->
            val position = if (index == 0) offset else hideThreshold + index * 1000 + offset
            if (position <= with(density) { 16.dp.roundToPx() }) {
                panelVisible = true
                lastPosition = position
                return@collect
            }
            if (abs(position - lastPosition) < deltaThreshold) return@collect
            panelVisible = !(position > lastPosition && position > hideThreshold)
            lastPosition = position
        }
    }

    fun openUrl(url: String) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, url.toUri())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: ActivityNotFoundException) {
            // Нечего открывать браузером — ничего не делаем, как веб без target.
        }
    }

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        AsciiWavesOverlay(enabled = settings.asciiWaves)

        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { viewModel.refresh(userInitiated = true) },
            state = pullState,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                // Индикатор живёт за верхней кромкой и выезжает вниз по мере
                // натяжения; в покое полностью скрыт, при обновлении крутится.
                val fraction = if (state.refreshing) 1f else pullState.distanceFraction.coerceIn(0f, 1f)
                Icon(
                    painter = painterResource(R.drawable.fain_logo),
                    contentDescription = null,
                    tint = colors.textMain,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(42.dp)
                        .graphicsLayer {
                            translationY = (fraction * 64.dp.toPx()) - 52.dp.toPx()
                            alpha = fraction
                            rotationZ = if (state.refreshing) spinAngle else fraction * 180f
                        },
                )
            },
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 64.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "header") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        FeedHeader(Modifier.widthIn(max = 680.dp).padding(horizontal = 20.dp))
                    }
                }

                if (state.items.isEmpty()) {
                    item(key = "status") {
                        StatusLine(
                            text = if (state.syncing) strings.syncing else strings.emptyFeed,
                            modifier = Modifier.widthIn(max = 680.dp).padding(horizontal = 20.dp),
                        )
                    }
                } else {
                    groups.forEach { (bucket, bucketItems) ->
                        item(key = "divider_${bucket}") {
                            Text(
                                text = strings.bucketLabel(bucket),
                                color = colors.textDim,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                letterSpacing = 2.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 0.dp)
                                    .padding(top = 34.dp, bottom = 24.dp),
                            )
                        }
                        items(bucketItems, key = { it.id }) { item ->
                            NewsCard(
                                item = item,
                                strings = strings,
                                analysisOpen = item.id in openAnalysisIds,
                                onToggleAnalysis = {
                                    openAnalysisIds = if (item.id in openAnalysisIds) {
                                        openAnalysisIds - item.id
                                    } else {
                                        openAnalysisIds + item.id
                                    }
                                },
                                onMarkRead = { viewModel.markRead(item.id) },
                                onOpenSource = { openUrl(item.url) },
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .padding(horizontal = 20.dp)
                                    .animateItem(),
                            )
                        }
                    }

                    if (groups.isEmpty()) {
                        item(key = "all_read") {
                            StatusLine(
                                text = strings.allRead,
                                modifier = Modifier.widthIn(max = 680.dp).padding(horizontal = 20.dp),
                            )
                        }
                    }
                }

                item(key = "footer") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        FeedFooter(
                            updatedLabel = strings.updated,
                            updatedText = RelativeTime.format(
                                isoDate = state.lastUpdated,
                                now = System.currentTimeMillis(),
                                language = settings.language,
                                forms = strings.time,
                            ),
                            onOpenGithub = { openUrl(GITHUB_URL) },
                            modifier = Modifier.widthIn(max = 680.dp).padding(horizontal = 20.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = panelVisible,
            enter = slideInVertically { -it },
            exit = slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_gear),
                    contentDescription = strings.settingsAria,
                    tint = colors.textDim,
                    modifier = Modifier.size(24.dp).clickable(onClick = onOpenSettings),
                )
            }
        }
    }
}

private const val GITHUB_URL = "https://github.com/free-autonomy-harness/fain"
