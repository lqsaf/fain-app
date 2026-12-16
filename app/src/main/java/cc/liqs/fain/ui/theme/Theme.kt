package cc.liqs.fain.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import cc.liqs.fain.data.model.FainFont
import cc.liqs.fain.data.model.UserSettings
import cc.liqs.fain.ui.i18n.Strings
import cc.liqs.fain.ui.i18n.stringsFor

val LocalFainColors = staticCompositionLocalOf { DarkPalette }
val LocalFainStrings = staticCompositionLocalOf<Strings> { stringsFor(cc.liqs.fain.data.model.FainLanguage.RU) }
val LocalFainFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }

fun FainFont.toFontFamily(): FontFamily = when (this) {
    FainFont.MONO -> FontFamily.Monospace
    FainFont.SANS -> FontFamily.SansSerif
    FainFont.SERIF -> FontFamily.Serif
    FainFont.CURSIVE -> FontFamily.Cursive
}

/**
 * Плотность без учёта пользовательского масштаба. Нужна элементам,
 * которые не должны «уезжать» из-под пальца, пока масштаб меняется
 * (ползунок масштаба интерфейса).
 */
val LocalUnscaledDensity = staticCompositionLocalOf { Density(1f) }

@Composable
fun FainTheme(
    settings: UserSettings,
    content: @Composable () -> Unit,
) {
    val palette = remember(settings.theme, settings.customColors) {
        paletteFor(settings.theme, settings.customColors)
    }
    val strings = remember(settings.language) { stringsFor(settings.language) }
    val fontFamily = remember(settings.font) { settings.font.toFontFamily() }
    val typography = remember(fontFamily) { fainTypography(fontFamily) }

    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.textMain,
            onPrimary = palette.background,
            background = palette.background,
            onBackground = palette.textMain,
            surface = palette.background,
            onSurface = palette.textMain,
            surfaceVariant = palette.analysisBg,
            onSurfaceVariant = palette.textMuted,
            outline = palette.borderSubtle,
        )
    } else {
        darkColorScheme(
            primary = palette.textMain,
            onPrimary = palette.background,
            background = palette.background,
            onBackground = palette.textMain,
            surface = palette.background,
            onSurface = palette.textMain,
            surfaceVariant = palette.analysisBg,
            onSurfaceVariant = palette.textMuted,
            outline = palette.borderSubtle,
        )
    }

    // Масштаб интерфейса из настроек: переопределяем плотность для всего
    // поддерева, поэтому масштабируются и dp-размеры, и sp-текст.
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, settings.uiScale) {
        Density(
            density = baseDensity.density * UserSettings.sanitizeUiScale(settings.uiScale),
            fontScale = baseDensity.fontScale,
        )
    }

    CompositionLocalProvider(
        LocalFainColors provides palette,
        LocalFainStrings provides strings,
        LocalDensity provides scaledDensity,
        LocalUnscaledDensity provides baseDensity,
        LocalFainFontFamily provides fontFamily,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}
