package cc.liqs.fain

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import cc.liqs.fain.ui.feed.FeedScreen
import cc.liqs.fain.ui.feed.FeedViewModel
import cc.liqs.fain.ui.settings.SettingsScreen
import cc.liqs.fain.ui.settings.SettingsViewModel

enum class FainScreen { FEED, SETTINGS }

/**
 * Двухэкранная навигация с нативной обработкой кнопки «назад».
 * Для двух экранов Navigation Compose не даёт практической пользы.
 */
@Composable
fun FainApp(
    services: FainServices,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    deepLinkId: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    var screen by rememberSaveable { mutableStateOf(FainScreen.FEED) }
    val settings by settingsViewModel.settings.collectAsState()
    val feedViewModel: FeedViewModel = viewModel(
        factory = FeedViewModel.factory(services.repository, services.bookmarksStore)
    )

    BackHandler(enabled = screen == FainScreen.SETTINGS) {
        screen = FainScreen.FEED
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (screen) {
            FainScreen.FEED -> FeedScreen(
                viewModel = feedViewModel,
                settings = settings,
                onOpenSettings = { screen = FainScreen.SETTINGS },
                deepLinkId = deepLinkId,
                onDeepLinkConsumed = onDeepLinkConsumed,
            )
            FainScreen.SETTINGS -> SettingsScreen(
                settingsViewModel = settingsViewModel,
                onBack = { screen = FainScreen.FEED },
            )
        }
    }
}
