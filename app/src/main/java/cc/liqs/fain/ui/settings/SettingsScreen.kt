package cc.liqs.fain.ui.settings

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import cc.liqs.fain.R
import cc.liqs.fain.data.model.CustomColorToken
import cc.liqs.fain.data.model.CustomColors
import cc.liqs.fain.data.model.FainFont
import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.data.model.FainTheme
import cc.liqs.fain.data.model.HexColor
import cc.liqs.fain.data.model.UserSettings
import cc.liqs.fain.domain.HsvColor
import cc.liqs.fain.push.PushEndpointStore
import cc.liqs.fain.ui.components.TermButton
import cc.liqs.fain.ui.components.TermCombobox
import cc.liqs.fain.ui.components.TermSlider
import cc.liqs.fain.ui.i18n.SettingsStrings
import cc.liqs.fain.ui.theme.LocalFainColors
import cc.liqs.fain.ui.theme.LocalFainFontFamily
import cc.liqs.fain.ui.theme.LocalFainStrings
import cc.liqs.fain.ui.theme.LocalUnscaledDensity
import cc.liqs.fain.ui.theme.paletteFor
import cc.liqs.fain.ui.theme.toTokenMap
import kotlinx.coroutines.delay
import org.unifiedpush.android.connector.UnifiedPush
import java.util.Locale
import kotlin.math.roundToInt

private const val WIDE_SCREEN_DP = 1120

@Composable
fun SettingsScreen(
    settingsViewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by settingsViewModel.settings.collectAsState()
    val strings = LocalFainStrings.current
    val colors = LocalFainColors.current
    val sectionStrings = strings.settings
    val isWideScreen = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp() > WIDE_SCREEN_DP.dp
    }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 64.dp + topInset,
                bottom = 56.dp,
                start = 20.dp,
                end = 20.dp,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "sections") {
                Column(Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SettingsSection(title = sectionStrings.interfaceSection) {
                        TermCombobox(
                            label = sectionStrings.themeLabel,
                            options = FainTheme.entries.map { it to sectionStrings.themes.getValue(it) },
                            selected = settings.theme,
                            onSelect = { theme ->
                                settingsViewModel.update { it.copy(theme = theme, customColors = CustomColors()) }
                            },
                        )
                        TermCombobox(
                            label = sectionStrings.fontLabel,
                            options = FainFont.entries.map { it to sectionStrings.fonts.getValue(it) },
                            selected = settings.font,
                            onSelect = { font -> settingsViewModel.update { it.copy(font = font) } },
                        )
                        FontPreview()
                        if (isWideScreen) {
                            TermCombobox(
                                label = sectionStrings.asciiLabel,
                                options = listOf(
                                    true to sectionStrings.asciiOn,
                                    false to sectionStrings.asciiOff,
                                ),
                                selected = settings.asciiWaves,
                                onSelect = { enabled -> settingsViewModel.update { it.copy(asciiWaves = enabled) } },
                            )
                        }
                        UiScaleSetting(
                            label = sectionStrings.uiScaleLabel,
                            scale = settings.uiScale,
                            onScaleChange = { scale -> settingsViewModel.update { it.copy(uiScale = scale) } },
                        )
                        PushSettings(strings = sectionStrings)
                        CustomColorsEditor(
                            theme = settings.theme,
                            custom = settings.customColors,
                            strings = sectionStrings,
                            onApply = { colorsValue ->
                                settingsViewModel.update { it.copy(customColors = colorsValue) }
                            },
                            onReset = {
                                settingsViewModel.update { it.copy(customColors = CustomColors()) }
                            },
                        )
                    }

                    SettingsSection(title = sectionStrings.languageSection) {
                        TermCombobox(
                            label = sectionStrings.langLabel,
                            options = listOf(
                                FainLanguage.RU to "ru // русский",
                                FainLanguage.EN to "en // english",
                                FainLanguage.ZH to "zh // 中文",
                            ),
                            selected = settings.language,
                            onSelect = { language -> settingsViewModel.update { it.copy(language = language) } },
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(onClick = onBack)
                    .padding(4.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = null,
                    tint = colors.textDim,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = sectionStrings.backToFeed,
                    color = colors.textDim,
                    fontFamily = LocalFainFontFamily.current,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp,
                )
            }
            Box(Modifier.weight(1f))
            Icon(
                painter = painterResource(R.drawable.ic_gear),
                contentDescription = strings.settingsAria,
                tint = colors.textMain,
                modifier = Modifier.size(24.dp).clickable(onClick = onBack),
            )
        }
    }
}

/** Обычная, всегда раскрытая секция настроек (как в типичных приложениях). */
@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalFainColors.current
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(
            text = title,
            color = colors.textMain,
            fontFamily = LocalFainFontFamily.current,
            fontSize = 16.sp,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(top = 22.dp, bottom = 14.dp),
        )
        content()
        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(top = 8.dp))
    }
}

/**
 * UnifiedPush: включение через установленный distributor (Sunup/ntfy),
 * показ endpoint и регистрация в GitHub-реестре (issue этого репозитория).
 */
@Composable
private fun PushSettings(strings: SettingsStrings) {
    val context = LocalContext.current
    val colors = LocalFainColors.current
    val endpoint by PushEndpointStore.endpoint.collectAsState()
    var distributor by remember { mutableStateOf(UnifiedPush.getSavedDistributor(context)) }
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(context) { PushEndpointStore.refresh(context) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(900)
            copied = false
        }
    }

    Text(
        text = strings.pushLabel,
        color = colors.textDim,
        fontFamily = LocalFainFontFamily.current,
        fontSize = 12.sp,
        letterSpacing = 1.5.sp,
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = distributor ?: strings.pushNoDistributor,
            color = if (distributor != null) colors.textMain else colors.textDim,
            fontFamily = LocalFainFontFamily.current,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        TermButton(text = strings.pushEnable) {
            val activity = context as? Activity
            if (activity != null) {
                UnifiedPush.tryUseCurrentOrDefaultDistributor(activity) { success ->
                    if (success) {
                        distributor = UnifiedPush.getSavedDistributor(context)
                        UnifiedPush.register(context, PushEndpointStore.INSTANCE)
                    }
                }
            }
        }
    }

    val currentEndpoint = endpoint
    if (currentEndpoint != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .background(colors.analysisBg)
                .border(1.dp, colors.borderSubtle)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = currentEndpoint,
                color = colors.textMain,
                fontFamily = LocalFainFontFamily.current,
                fontSize = 11.sp,
            )
        }
        Row(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TermButton(text = if (copied) strings.pushCopied else strings.pushCopy) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("fain endpoint", currentEndpoint))
                copied = true
            }
            TermButton(text = strings.pushRegister) {
                val issueUrl = "https://github.com/lqsaf/fain-app/issues/new" +
                    "?title=" + Uri.encode("push-endpoint") +
                    "&body=" + Uri.encode(currentEndpoint)
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, issueUrl.toUri()))
                } catch (_: ActivityNotFoundException) {
                    // Нечего открывать браузером.
                }
            }
        }
    } else {
        Text(
            text = strings.pushNoEndpoint,
            color = colors.textDim,
            fontFamily = LocalFainFontFamily.current,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 10.dp),
        )
    }

    Text(
        text = strings.pushHint,
        color = colors.textDim,
        fontFamily = LocalFainFontFamily.current,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 18.dp),
    )
}

/** Живое превью выбранного шрифта в рамке терминального стиля. */
@Composable
private fun FontPreview() {
    val colors = LocalFainColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp)
            .background(colors.analysisBg)
            .border(1.dp, colors.borderSubtle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = "fain free ai news 0123456789",
            color = colors.textMain,
            fontFamily = LocalFainFontFamily.current,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun UiScaleSetting(
    label: String,
    scale: Float,
    onScaleChange: (Float) -> Unit,
) {
    val colors = LocalFainColors.current
    // Ползунок «плавающий»: сам блок рисуется в исходной плотности, поэтому
    // при изменении масштаба интерфейса он не уезжает из-под пальца.
    CompositionLocalProvider(LocalDensity provides LocalUnscaledDensity.current) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    color = colors.textDim,
                    fontFamily = LocalFainFontFamily.current,
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp,
                )
                Text(
                    text = "${UserSettings.uiScalePercent(scale)}%",
                    color = colors.textMain,
                    fontFamily = LocalFainFontFamily.current,
                    fontSize = 13.sp,
                )
            }
            TermSlider(
                value = scale,
                onValueChange = onScaleChange,
                valueRange = UserSettings.MIN_UI_SCALE..UserSettings.MAX_UI_SCALE,
                steps = UserSettings.UI_SCALE_STEPS,
            )
        }
    }
}

@Composable
private fun CustomColorsEditor(
    theme: FainTheme,
    custom: CustomColors,
    strings: SettingsStrings,
    onApply: (CustomColors) -> Unit,
    onReset: () -> Unit,
) {
    val colors = LocalFainColors.current
    val themeValues = remember(theme) { paletteFor(theme).toTokenMap() }
    var values by remember { mutableStateOf(paletteFor(theme, custom).toTokenMap()) }
    var paletteToken by remember { mutableStateOf<CustomColorToken?>(null) }

    // Смена темы или сброс (custom пуст) возвращают поля к палитре темы.
    LaunchedEffect(theme, custom) {
        if (custom.isEmpty) values = themeValues
    }

    fun commit(next: Map<CustomColorToken, String>) {
        values = next
        onApply(CustomColors.fromHexDelta(themeValues, next))
    }

    Text(
        text = strings.customColorsLabel,
        color = colors.textDim,
        fontFamily = LocalFainFontFamily.current,
        fontSize = 12.sp,
        letterSpacing = 1.5.sp,
    )
    Text(
        text = strings.customColorsHint,
        color = colors.textDim,
        fontFamily = LocalFainFontFamily.current,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
    )

    CustomColorToken.entries.forEach { token ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = strings.colorLabels[token]) { paletteToken = token }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.colorLabels[token] ?: token.name.lowercase(),
                color = colors.textMuted,
                fontFamily = LocalFainFontFamily.current,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = HexColor.normalize(values[token]) ?: "—",
                color = colors.textDim,
                fontFamily = LocalFainFontFamily.current,
                fontSize = 11.sp,
                modifier = Modifier.padding(end = 10.dp),
            )
            ColorSwatch(hex = values[token])
        }
    }

    Row(
        modifier = Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TermButton(
            text = strings.resetColors,
            onClick = {
                values = themeValues
                onReset()
            },
        )
    }

    paletteToken?.let { token ->
        ColorPickerDialog(
            title = strings.paletteTitle,
            strings = strings,
            initialHex = values[token],
            onApply = { hex ->
                commit(values + (token to hex))
                paletteToken = null
            },
            onClear = {
                commit(values + (token to themeValues[token].orEmpty()))
                paletteToken = null
            },
            onDismiss = { paletteToken = null },
        )
    }
}

@Composable
private fun ColorSwatch(
    hex: String?,
    size: Dp = 28.dp,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalFainColors.current
    val parsed = HexColor.parse(hex)
    Box(
        modifier = Modifier
            .size(size)
            .background(parsed?.let { Color(it) } ?: Color.Transparent)
            .border(1.dp, colors.borderSubtle)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    )
}

private fun hexOf(hsv: HsvColor): String =
    String.format(Locale.US, "#%06X", hsv.toArgb() and 0xFFFFFF)

/**
 * Нативный color picker в стиле приложения: квадрат насыщенность/яркость
 * (тап и перетаскивание), ползунок оттенка и hex-поле для точного ввода.
 */
@Composable
private fun ColorPickerDialog(
    title: String,
    strings: SettingsStrings,
    initialHex: String?,
    onApply: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalFainColors.current
    val initialHsv = remember {
        HexColor.parse(initialHex)?.let { HsvColor.fromArgb(it) } ?: HsvColor(hue = 0f, saturation = 0f, value = 1f)
    }
    var hsv by remember { mutableStateOf(initialHsv) }
    var hexText by remember { mutableStateOf(hexOf(initialHsv)) }

    fun commit(next: HsvColor) {
        hsv = next
        hexText = hexOf(next)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .background(colors.analysisBg)
                    .border(1.dp, colors.borderSubtle)
                    .padding(16.dp),
            ) {
                Text(
                    text = title,
                    color = colors.textDim,
                    fontFamily = LocalFainFontFamily.current,
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp,
                )
                Spacer(Modifier.height(12.dp))

                SaturationValueSquare(
                    hsv = hsv,
                    onChange = { saturation, value ->
                        commit(hsv.copy(saturation = saturation, value = value))
                    },
                )
                Spacer(Modifier.height(10.dp))

                HueSlider(hue = hsv.normalizedHue) { hue -> commit(hsv.copy(hue = hue)) }
                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColorSwatch(hex = hexOf(hsv), size = 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.pickerHexLabel,
                        color = colors.textDim,
                        fontFamily = LocalFainFontFamily.current,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = hexText,
                        onValueChange = { raw ->
                            hexText = raw
                            HexColor.parse(raw)?.let { hsv = HsvColor.fromArgb(it) }
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = LocalFainFontFamily.current,
                            fontSize = 13.sp,
                            color = colors.textMain,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, colors.borderSubtle)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TermButton(text = strings.pickerClear, onClick = onClear)
                    Spacer(Modifier.width(10.dp))
                    TermButton(
                        text = strings.pickerDone,
                        active = true,
                        onClick = { onApply(hexOf(hsv)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SaturationValueSquare(
    hsv: HsvColor,
    onChange: (saturation: Float, value: Float) -> Unit,
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val hueColor = Color.hsv(hsv.normalizedHue, 1f, 1f)

    fun update(position: Offset) {
        if (boxSize.width == 0 || boxSize.height == 0) return
        onChange(
            (position.x / boxSize.width).coerceIn(0f, 1f),
            (1f - position.y / boxSize.height).coerceIn(0f, 1f),
        )
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .onSizeChanged { boxSize = it }
            .pointerInput(hsv.normalizedHue) { detectTapGestures { update(it) } }
            .pointerInput(hsv.normalizedHue) {
                detectDragGestures { change, _ ->
                    change.consume()
                    update(change.position)
                }
            },
    ) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))

        val center = Offset(
            x = hsv.normalizedSaturation * size.width,
            y = (1f - hsv.normalizedValue) * size.height,
        )
        drawCircle(Color.Black, radius = 9.dp.toPx(), center = center, style = Stroke(3.dp.toPx()))
        drawCircle(Color.White, radius = 9.dp.toPx(), center = center, style = Stroke(1.5.dp.toPx()))
    }
}

@Composable
private fun HueSlider(hue: Float, onChange: (hue: Float) -> Unit) {
    var boxWidth by remember { mutableStateOf(0) }

    fun update(x: Float) {
        if (boxWidth > 0) onChange((x / boxWidth * 360f).coerceIn(0f, 359.9f))
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .onSizeChanged { boxWidth = it.width }
            .pointerInput(Unit) { detectTapGestures { update(it.x) } }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    update(change.position.x)
                }
            },
    ) {
        drawRect(
            Brush.horizontalGradient(
                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
            )
        )
        val x = hue / 360f * size.width
        val thumbWidth = 10.dp.toPx()
        val topLeft = Offset(x - thumbWidth / 2f, 0f)
        drawRect(Color.Black, topLeft = topLeft, size = Size(thumbWidth, size.height), style = Stroke(3.dp.toPx()))
        drawRect(Color.White, topLeft = topLeft, size = Size(thumbWidth, size.height), style = Stroke(1.dp.toPx()))
    }
}
