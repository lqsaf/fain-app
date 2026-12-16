package cc.liqs.fain.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.data.model.UserSettings
import cc.liqs.fain.ui.theme.FainTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import cc.liqs.fain.ui.theme.LocalFainFontFamily

enum class UpdateDialogState {
    DETAILS,
    DOWNLOADING,
    PERMISSION_REQUIRED,
    READY_TO_INSTALL,
    ERROR
}

@Composable
fun UpdateDialog(
    updateInfo: UpdateInfo,
    currentVersion: String,
    bgColor: Color,
    textColor: Color,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var state by remember { mutableStateOf(UpdateDialogState.DETAILS) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(0L) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    val apkFile = remember(updateInfo.latestVersion) {
        File(context.cacheDir, "updates/fain-${updateInfo.latestVersion}.apk")
    }

    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner, state) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (state == UpdateDialogState.PERMISSION_REQUIRED && UpdateChecker.canInstallPackages(context)) {
                    if (apkFile.exists()) {
                        state = UpdateDialogState.READY_TO_INSTALL
                        UpdateChecker.installApk(context, apkFile)
                    }
                }
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
        }
    }

    fun startDownload() {
        downloadJob?.cancel()
        state = UpdateDialogState.DOWNLOADING
        downloadProgress = 0f
        downloadedBytes = 0L
        totalBytes = 0L

        downloadJob = coroutineScope.launch {
            val success = UpdateChecker.downloadApk(
                downloadUrl = updateInfo.downloadUrl,
                destinationFile = apkFile,
                onProgress = { current, total ->
                    downloadedBytes = current
                    totalBytes = total
                    if (total > 0) {
                        downloadProgress = current.toFloat() / total.toFloat()
                    }
                }
            )

            if (success && apkFile.exists()) {
                if (UpdateChecker.canInstallPackages(context)) {
                    state = UpdateDialogState.READY_TO_INSTALL
                    UpdateChecker.installApk(context, apkFile)
                } else {
                    state = UpdateDialogState.PERMISSION_REQUIRED
                }
            } else {
                state = UpdateDialogState.ERROR
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        apkFile.delete()
        state = UpdateDialogState.DETAILS
    }

    Dialog(
        onDismissRequest = {
            downloadJob?.cancel()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        UpdateDialogLayout(
            updateInfo = updateInfo,
            currentVersion = currentVersion,
            state = state,
            downloadProgress = downloadProgress,
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            bgColor = bgColor,
            textColor = textColor,
            onDismiss = {
                downloadJob?.cancel()
                onDismiss()
            },
            onStartDownload = { startDownload() },
            onCancelDownload = { cancelDownload() },
            onOpenSettings = {
                UpdateChecker.openInstallPermissionSettings(context)
            },
            onInstall = {
                if (apkFile.exists()) {
                    UpdateChecker.installApk(context, apkFile)
                } else {
                    startDownload()
                }
            },
            onOpenBrowser = {
                val intent = Intent(Intent.ACTION_VIEW, updateInfo.releaseUrl.toUri()).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                onDismiss()
            }
        )
    }
}

@Composable
private fun UpdateDialogLayout(
    updateInfo: UpdateInfo,
    currentVersion: String,
    state: UpdateDialogState,
    downloadProgress: Float,
    downloadedBytes: Long,
    totalBytes: Long,
    bgColor: Color,
    textColor: Color,
    onDismiss: () -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenSettings: () -> Unit,
    onInstall: () -> Unit,
    onOpenBrowser: () -> Unit,
) {
    val isLight = bgColor.luminance() > 0.5f

    val textMain = if ((textColor != Color.Unspecified) && (textColor != Color.Black) && (textColor != Color.White)) {
        textColor
    } else {
        if (isLight) Color(0xFF121212) else Color(0xFFFFFFFF)
    }

    val textMuted = if (isLight) Color(0xFF4A4A46) else Color(0xFF9A9A9A)
    val textDim = if (isLight) Color(0xFF85857F) else Color(0xFF525252)
    val borderSubtle = if (isLight) Color(0xFFDDDDD5) else Color(0xFF1F1F1F)
    val analysisBg = if (isLight) Color(0xFFEAEAE2) else Color(0xFF0A0A0A)
    val dialogBg = if (isLight) Color(0xFFF4F4F0) else Color(0xFF000000)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .width(360.dp)
                .background(dialogBg)
                .border(1.dp, borderSubtle)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* prevent click through */ }
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                val headerTag = when (state) {
                    UpdateDialogState.DETAILS -> "// доступно обновление"
                    UpdateDialogState.DOWNLOADING -> "// загрузка обновления"
                    UpdateDialogState.PERMISSION_REQUIRED -> "// требуется разрешение"
                    UpdateDialogState.READY_TO_INSTALL -> "// обновление готово"
                    UpdateDialogState.ERROR -> "// ошибка загрузки"
                }

                Text(
                    text = headerTag,
                    fontFamily = LocalFainFontFamily.current,
                    fontSize = 12.sp,
                    color = textDim,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "fain ${updateInfo.latestVersion}",
                    fontFamily = LocalFainFontFamily.current,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textMain,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                val subtitleText = when (state) {
                    UpdateDialogState.DETAILS -> "текущая версия: v$currentVersion"
                    UpdateDialogState.DOWNLOADING -> {
                        val pct = (downloadProgress * 100).toInt()
                        if (totalBytes > 0) {
                            "$pct% (${formatFileSize(downloadedBytes)} / ${formatFileSize(totalBytes)})"
                        } else if (downloadedBytes > 0) {
                            formatFileSize(downloadedBytes)
                        } else {
                            "соединение..."
                        }
                    }
                    UpdateDialogState.PERMISSION_REQUIRED -> "установка из неизвестных источников"
                    UpdateDialogState.READY_TO_INSTALL -> "установщик пакета запущен"
                    UpdateDialogState.ERROR -> "не удалось скачать apk"
                }

                Text(
                    text = subtitleText,
                    fontFamily = LocalFainFontFamily.current,
                    fontSize = 12.sp,
                    color = textMuted,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                when (state) {
                    UpdateDialogState.DETAILS -> {
                        if (!updateInfo.releaseNotes.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(analysisBg)
                                    .border(width = 1.dp, color = borderSubtle)
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "ЧТО НОВОГО:",
                                        fontFamily = LocalFainFontFamily.current,
                                        fontSize = 11.sp,
                                        color = textDim,
                                        letterSpacing = 1.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    val scrollState = rememberScrollState()
                                    Text(
                                        text = cleanReleaseNotes(updateInfo.releaseNotes),
                                        fontFamily = LocalFainFontFamily.current,
                                        fontSize = 13.sp,
                                        color = textMuted,
                                        lineHeight = 18.sp,
                                        modifier = Modifier
                                            .heightIn(max = 140.dp)
                                            .verticalScroll(scrollState)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TermButton(
                                text = "[позже]",
                                isActive = false,
                                textMain = textMain,
                                textMuted = textMuted,
                                borderSubtle = borderSubtle,
                                dialogBg = dialogBg,
                                onClick = onDismiss
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            TermButton(
                                text = "[обновиться]",
                                isActive = true,
                                textMain = textMain,
                                textMuted = textMuted,
                                borderSubtle = borderSubtle,
                                dialogBg = dialogBg,
                                onClick = onStartDownload
                            )
                        }
                    }

                    UpdateDialogState.DOWNLOADING -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(analysisBg)
                                .border(width = 1.dp, color = borderSubtle)
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = formatProgressBar(downloadProgress),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textMain,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "загрузка apk напрямую...",
                                    fontFamily = LocalFainFontFamily.current,
                                    fontSize = 11.sp,
                                    color = textDim
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TermButton(
                                text = "[отмена]",
                                isActive = false,
                                textMain = textMain,
                                textMuted = textMuted,
                                borderSubtle = borderSubtle,
                                dialogBg = dialogBg,
                                onClick = onCancelDownload
                            )
                        }
                    }

                    UpdateDialogState.PERMISSION_REQUIRED -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(analysisBg)
                                .border(width = 1.dp, color = borderSubtle)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "для завершения установки разрешите fain установку приложений в системных настройках.",
                                fontFamily = LocalFainFontFamily.current,
                                fontSize = 12.sp,
                                color = textMuted,
                                lineHeight = 17.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TermButton(
                                text = "[позже]",
                                isActive = false,
                                textMain = textMain,
                                textMuted = textMuted,
                                borderSubtle = borderSubtle,
                                dialogBg = dialogBg,
                                onClick = onDismiss
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            TermButton(
                                text = "[настройки]",
                                isActive = true,
                                textMain = textMain,
                                textMuted = textMuted,
                                borderSubtle = borderSubtle,
                                dialogBg = dialogBg,
                                onClick = onOpenSettings
                            )
                        }
                    }

                    UpdateDialogState.READY_TO_INSTALL -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(analysisBg)
                                .border(width = 1.dp, color = borderSubtle)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "обновление скачано. если системный установщик не открылся, нажмите [установить].",
                                fontFamily = LocalFainFontFamily.current,
                                fontSize = 12.sp,
                                color = textMuted,
                                lineHeight = 17.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TermButton(
                                text = "[закрыть]",
                                isActive = false,
                                textMain = textMain,
                                textMuted = textMuted,
                                borderSubtle = borderSubtle,
                                dialogBg = dialogBg,
                                onClick = onDismiss
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            TermButton(
                                text = "[установить]",
                                isActive = true,
                                textMain = textMain,
                                textMuted = textMuted,
                                borderSubtle = borderSubtle,
                                dialogBg = dialogBg,
                                onClick = onInstall
                            )
                        }
                    }

                    UpdateDialogState.ERROR -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(analysisBg)
                                .border(width = 1.dp, color = borderSubtle)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "не удалось скачать apk. проверьте подключение или откройте страницу релиза в браузере.",
                                fontFamily = LocalFainFontFamily.current,
                                fontSize = 12.sp,
                                color = textMuted,
                                lineHeight = 17.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TermButton(
                                text = "[браузер]",
                                isActive = false,
                                textMain = textMain,
                                textMuted = textMuted,
                                borderSubtle = borderSubtle,
                                dialogBg = dialogBg,
                                onClick = onOpenBrowser
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            TermButton(
                                text = "[повторить]",
                                isActive = true,
                                textMain = textMain,
                                textMuted = textMuted,
                                borderSubtle = borderSubtle,
                                dialogBg = dialogBg,
                                onClick = onStartDownload
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TermButton(
    text: String,
    isActive: Boolean,
    textMain: Color,
    textMuted: Color,
    borderSubtle: Color,
    dialogBg: Color,
    onClick: () -> Unit
) {
    val buttonBg = if (isActive) textMain else Color.Transparent
    val textColor = if (isActive) dialogBg else textMuted
    val borderColor = if (isActive) textMain else borderSubtle

    Box(
        modifier = Modifier
            .background(buttonBg)
            .border(1.dp, borderColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = LocalFainFontFamily.current,
            fontSize = 13.sp,
            color = textColor,
            letterSpacing = 0.8.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
        )
    }
}

internal fun formatProgressBar(progress: Float, length: Int = 18): String {
    val clamped = progress.coerceIn(0f, 1f)
    val filled = (clamped * length).toInt()
    val empty = (length - filled).coerceAtLeast(0)
    val body = if (filled > 0) "=".repeat(maxOf(0, filled - 1)) + ">" else ""
    val spaces = " ".repeat(empty)
    return "[$body$spaces]"
}

internal fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return ""
    val kb = bytes.toDouble() / 1024.0
    return if (kb < 1024.0) {
        String.format(Locale.US, "%.1f KB", kb)
    } else {
        String.format(Locale.US, "%.1f MB", kb / 1024.0)
    }
}

internal fun cleanReleaseNotes(notes: String): String {
    return notes
        .replace(Regex("\\[!\\[.*?]\\(.*?\\)]\\(.*?\\)"), "")
        .replace(Regex("!\\[[^]]*]\\([^)]*\\)"), "")
        .replace(Regex("\\[([^]]*)]\\([^)]*\\)"), "$1")
        .replace(Regex("<[^>]*>"), "")
        .replace(Regex("#+\\s*"), "")
        .replace("**", "")
        .replace("`", "")
        .lines()
        .joinToString("\n") { it.trimEnd() }
        .trim()
}

@Preview(name = "Dark Theme", showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun UpdateDialogPreviewDark() {
    FainTheme(settings = UserSettings(language = FainLanguage.RU, theme = cc.liqs.fain.data.model.FainTheme.DARK)) {
        UpdateDialogLayout(
            updateInfo = UpdateInfo(
                latestVersion = "v0.5",
                releaseUrl = "https://github.com/lqsaf/fain-app/releases",
                downloadUrl = "",
                releaseNotes = "- Добавлена проверка обновлений\n- Фирменный темный стиль fain\n- Улучшена производительность"
            ),
            currentVersion = "0.4",
            state = UpdateDialogState.DETAILS,
            downloadProgress = 0.45f,
            downloadedBytes = 5_000_000L,
            totalBytes = 11_000_000L,
            bgColor = Color.Black,
            textColor = Color.White,
            onDismiss = {},
            onStartDownload = {},
            onCancelDownload = {},
            onOpenSettings = {},
            onInstall = {},
            onOpenBrowser = {}
        )
    }
}

@Preview(name = "Dark Theme Downloading", showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun UpdateDialogPreviewDownloading() {
    FainTheme(settings = UserSettings(language = FainLanguage.RU, theme = cc.liqs.fain.data.model.FainTheme.DARK)) {
        UpdateDialogLayout(
            updateInfo = UpdateInfo(
                latestVersion = "v0.5",
                releaseUrl = "https://github.com/lqsaf/fain-app/releases",
                downloadUrl = "",
                releaseNotes = null
            ),
            currentVersion = "0.4",
            state = UpdateDialogState.DOWNLOADING,
            downloadProgress = 0.65f,
            downloadedBytes = 7_150_000L,
            totalBytes = 11_000_000L,
            bgColor = Color.Black,
            textColor = Color.White,
            onDismiss = {},
            onStartDownload = {},
            onCancelDownload = {},
            onOpenSettings = {},
            onInstall = {},
            onOpenBrowser = {}
        )
    }
}

@Preview(name = "Light Theme", showBackground = true, backgroundColor = 0xFFF4F4F0)
@Composable
private fun UpdateDialogPreviewLight() {
    FainTheme(settings = UserSettings(language = FainLanguage.RU, theme = cc.liqs.fain.data.model.FainTheme.LIGHT)) {
        UpdateDialogLayout(
            updateInfo = UpdateInfo(
                latestVersion = "v0.5",
                releaseUrl = "https://github.com/lqsaf/fain-app/releases",
                downloadUrl = "",
                releaseNotes = "- Светлая тема приложения\n- Исправление ошибок"
            ),
            currentVersion = "0.4",
            state = UpdateDialogState.DETAILS,
            downloadProgress = 0f,
            downloadedBytes = 0L,
            totalBytes = 0L,
            bgColor = Color(0xFFF4F4F0),
            textColor = Color(0xFF121212),
            onDismiss = {},
            onStartDownload = {},
            onCancelDownload = {},
            onOpenSettings = {},
            onInstall = {},
            onOpenBrowser = {}
        )
    }
}
