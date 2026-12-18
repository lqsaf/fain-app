package cc.liqs.fain.ui.feed

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import cc.liqs.fain.R
import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.data.model.NewsItem
import cc.liqs.fain.data.model.UserSettings
import cc.liqs.fain.domain.FeedView
import cc.liqs.fain.domain.RelativeTime
import cc.liqs.fain.domain.TimeBuckets
import cc.liqs.fain.ui.components.AsciiWavesOverlay
import cc.liqs.fain.ui.components.FeedFooter
import cc.liqs.fain.ui.components.FeedHeader
import cc.liqs.fain.ui.components.NewsCard
import cc.liqs.fain.ui.components.StatusLine
import cc.liqs.fain.ui.components.TermButton
import cc.liqs.fain.ui.i18n.Strings
import cc.liqs.fain.ui.notifications.NewsNotifier
import cc.liqs.fain.ui.theme.LocalFainColors
import cc.liqs.fain.ui.theme.LocalFainFontFamily
import cc.liqs.fain.ui.theme.LocalFainStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun FeedScreen(
    viewModel: FeedViewModel,
    settings: UserSettings,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    deepLinkId: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val colors = LocalFainColors.current
    val strings = LocalFainStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()
    var panelVisible by remember { mutableStateOf(true) }
    var openAnalysisIds by rememberSaveable { mutableStateOf(setOf<String>()) }

    val now = remember(state.items, state.readIds, state.bookmarks, state.bookmarksOnly) {
        System.currentTimeMillis()
    }
    val groups = remember(state.items, state.readIds, state.bookmarks, state.bookmarksOnly, now) {
        val visible = FeedView.visibleItems(
            items = state.items,
            readIds = state.readIds,
            bookmarks = state.bookmarks,
            bookmarksOnly = state.bookmarksOnly,
        )
        TimeBuckets.group(visible, now)
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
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

    // Автообновление: тихо опрашиваем ленту раз в 10 секунд, пока экран
    // активен. Новые новости копятся в плашке «к новым», а не вставляются
    // под пальцем.
    val lifecycleOwner = context as? LifecycleOwner
    LaunchedEffect(lifecycleOwner, viewModel) {
        if (lifecycleOwner == null) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(FeedViewModel.POLL_INTERVAL_MS)
                viewModel.pollForUpdates()
            }
        }
    }

    // Deep link из уведомления: раскрыть анализ и проскроллить к новости.
    LaunchedEffect(deepLinkId, groups) {
        val id = deepLinkId ?: return@LaunchedEffect
        if (state.items.none { it.id == id }) {
            onDeepLinkConsumed()
            return@LaunchedEffect
        }
        val index = FeedView.lazyIndexFor(groups, id, leadingItems = 2)
        if (index != null) {
            openAnalysisIds = openAnalysisIds + id
            listState.animateScrollToItem(index)
        }
        onDeepLinkConsumed()
    }

    // Уведомления о новых новостях, найденных автоопросом.
    val notifier = remember(context) { NewsNotifier(context.applicationContext) }
    LaunchedEffect(viewModel) {
        viewModel.newItems.collect { items -> notifier.notifyNewItems(items) }
    }

    fun openUrl(url: String) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, url.toUri())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: ActivityNotFoundException) {
            // Нечего открывать браузером.
        }
    }

    fun share(item: NewsItem) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.displayTitle)
            putExtra(Intent.EXTRA_TEXT, "${item.displayTitle}\n${item.url}")
        }
        context.startActivity(Intent.createChooser(intent, null))
    }

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        AsciiWavesOverlay(enabled = settings.asciiWaves)

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 64.dp + topInset, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "header") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    FeedHeader(Modifier.widthIn(max = 680.dp).padding(horizontal = 20.dp))
                }
            }

            if (state.items.isNotEmpty()) {
                item(key = "filter") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TermButton(
                                text = strings.allNews,
                                active = !state.bookmarksOnly,
                                onClick = { viewModel.setBookmarksOnly(false) },
                            )
                            TermButton(
                                text = if (state.bookmarks.isEmpty()) {
                                    strings.bookmarks
                                } else {
                                    "${strings.bookmarks} ${state.bookmarks.size}"
                                },
                                active = state.bookmarksOnly,
                                onClick = { viewModel.setBookmarksOnly(true) },
                            )
                        }
                    }
                }
            }

            when {
                state.items.isEmpty() -> item(key = "status") {
                    StatusLine(
                        text = if (state.syncing) strings.syncing else strings.emptyFeed,
                        modifier = Modifier.widthIn(max = 680.dp).padding(horizontal = 20.dp),
                    )
                }

                groups.isEmpty() -> item(key = "status") {
                    StatusLine(
                        text = if (state.bookmarksOnly) strings.noBookmarks else strings.allRead,
                        modifier = Modifier.widthIn(max = 680.dp).padding(horizontal = 20.dp),
                    )
                }

                else -> groups.forEach { (bucket, bucketItems) ->
                    item(key = "divider_${bucket}") {
                        Text(
                            text = strings.bucketLabel(bucket),
                            color = colors.textDim,
                            fontFamily = LocalFainFontFamily.current,
                            fontSize = 12.sp,
                            letterSpacing = 2.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 34.dp, bottom = 24.dp),
                        )
                    }
                    items(bucketItems, key = { it.id }) { item ->
                        SwipeableNewsCard(
                            item = item,
                            strings = strings,
                            analysisOpen = item.id in openAnalysisIds,
                            isBookmarked = item.id in state.bookmarks,
                            onToggleAnalysis = {
                                openAnalysisIds = if (item.id in openAnalysisIds) {
                                    openAnalysisIds - item.id
                                } else {
                                    openAnalysisIds + item.id
                                }
                            },
                            onMarkRead = { viewModel.markRead(item.id) },
                            onToggleBookmark = { viewModel.toggleBookmark(item.id) },
                            onOpenSource = { openUrl(item.url) },
                            onShare = { share(item) },
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 20.dp)
                                .animateItem(),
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

        AnimatedVisibility(
            visible = state.hasPending,
            enter = slideInVertically { -it },
            exit = slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 52.dp),
        ) {
            Box(
                modifier = Modifier
                    .background(colors.background)
                    .border(1.dp, colors.textMain)
                    .clickable {
                        viewModel.applyPending()
                        scope.launch { listState.animateScrollToItem(0) }
                    }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    text = newItemsText(state.pendingItems.size, strings, settings.language),
                    color = colors.textMain,
                    fontFamily = LocalFainFontFamily.current,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp,
                )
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

@Composable
private fun SwipeableNewsCard(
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
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { distance -> distance * 0.4f },
    )
    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                onToggleBookmark()
                dismissState.reset()
            }
            SwipeToDismissBoxValue.EndToStart -> onMarkRead()
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val target = dismissState.targetValue
            Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                contentAlignment = when (dismissState.dismissDirection) {
                    SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                    else -> Alignment.CenterEnd
                },
            ) {
                if (target != SwipeToDismissBoxValue.Settled) {
                    Text(
                        text = if (target == SwipeToDismissBoxValue.StartToEnd) {
                            strings.bookmarkAction
                        } else {
                            strings.markReadAction
                        },
                        color = colors.textDim,
                        fontFamily = LocalFainFontFamily.current,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                    )
                }
            }
        },
    ) {
        NewsCard(
            item = item,
            strings = strings,
            analysisOpen = analysisOpen,
            isBookmarked = isBookmarked,
            onToggleAnalysis = onToggleAnalysis,
            onMarkRead = onMarkRead,
            onToggleBookmark = onToggleBookmark,
            onOpenSource = onOpenSource,
            onShare = onShare,
            modifier = Modifier.background(colors.background),
        )
    }
}

private fun newItemsText(count: Int, strings: Strings, language: FainLanguage): String =
    when (language) {
        FainLanguage.RU -> "↑ $count ${RelativeTime.pluralRu(count, strings.newItemsForms)}"
        FainLanguage.ZH -> "↑ $count${strings.newItemsForms.first()}"
        FainLanguage.EN -> "↑ $count ${strings.newItemsForms.first()}"
    }

private const val GITHUB_URL = "https://github.com/free-autonomy-harness/fain"
