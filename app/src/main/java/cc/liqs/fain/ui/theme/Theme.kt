package cc.liqs.fain.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import cc.liqs.fain.data.model.UserSettings
import cc.liqs.fain.ui.i18n.Strings
import cc.liqs.fain.ui.i18n.stringsFor

val LocalFainColors = staticCompositionLocalOf { DarkPalette }
val LocalFainStrings = staticCompositionLocalOf<Strings> { stringsFor(cc.liqs.fain.data.model.FainLanguage.RU) }

@Composable
fun FainTheme(
    settings: UserSettings,
    content: @Composable () -> Unit,
) {
    val palette = remember(settings.theme, settings.customColors) {
        paletteFor(settings.theme, settings.customColors)
    }
    val strings = remember(settings.language) { stringsFor(settings.language) }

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

    CompositionLocalProvider(
        LocalFainColors provides palette,
        LocalFainStrings provides strings,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
