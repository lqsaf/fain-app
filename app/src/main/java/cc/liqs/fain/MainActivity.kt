package cc.liqs.fain

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import cc.liqs.fain.ui.UpdateChecker
import cc.liqs.fain.ui.UpdateDialog
import cc.liqs.fain.ui.UpdateInfo
import cc.liqs.fain.push.PushEndpointStore
import cc.liqs.fain.ui.notifications.NewsNotifier
import cc.liqs.fain.ui.settings.SettingsViewModel
import cc.liqs.fain.ui.theme.FainTheme
import cc.liqs.fain.ui.theme.LocalFainColors
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* отказ: уведомления тихо пропускаются */ }

    /** id новости из уведомления; после обработки очищается. */
    private val pendingNewsId = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingNewsId.value = intent?.getStringExtra(EXTRA_NEWS_ID)
        val services = FainServices(this)

        val notifier = NewsNotifier(applicationContext)
        notifier.ensureChannels()
        PushEndpointStore.refresh(applicationContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val settingsViewModel: SettingsViewModel =
                viewModel(factory = SettingsViewModel.factory(services.settingsStore))
            val settings by settingsViewModel.settings.collectAsState()

            FainTheme(settings = settings) {
                val colors = LocalFainColors.current

                SideEffect {
                    val style = if (colors.isLight) {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }

                val currentVersion = remember { UpdateChecker.getAppVersion(this) }
                var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }

                LaunchedEffect(Unit) {
                    UpdateChecker.checkForUpdates(currentVersion)?.let { update ->
                        updateInfo = update
                        notifier.notifyAppUpdate(update.latestVersion)
                    }
                }

                val deepLinkId by pendingNewsId.collectAsState()
                FainApp(
                    services = services,
                    settingsViewModel = settingsViewModel,
                    deepLinkId = deepLinkId,
                    onDeepLinkConsumed = { pendingNewsId.value = null },
                )

                updateInfo?.let { info ->
                    UpdateDialog(
                        updateInfo = info,
                        currentVersion = currentVersion,
                        bgColor = colors.background,
                        textColor = colors.textMain,
                        onDismiss = { updateInfo = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingNewsId.value = intent.getStringExtra(EXTRA_NEWS_ID)
    }

    companion object {
        const val EXTRA_NEWS_ID = "news_id"
    }
}
