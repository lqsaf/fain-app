package cc.liqs.fain.model

import cc.liqs.fain.data.model.CustomColorToken
import cc.liqs.fain.data.model.CustomColors
import cc.liqs.fain.data.model.FainFont
import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.data.model.FainTheme
import cc.liqs.fain.data.model.HexColor
import cc.liqs.fain.data.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class UserSettingsTest {

    @Test
    fun hexColorParsesShortAndLongForms() {
        assertEquals(0xFFFFFFFF.toInt(), HexColor.parse("#fff"))
        assertEquals(0xFFFF0000.toInt(), HexColor.parse("#FF0000"))
        assertEquals(0xFFFF0000.toInt(), HexColor.parse("ff0000"))
        assertNull(HexColor.parse("#12"))
        assertNull(HexColor.parse("red"))
        assertNull(HexColor.parse(null))
    }

    @Test
    fun hexColorNormalizes() {
        assertEquals("#AABBCC", HexColor.normalize("#abc"))
        assertEquals("#AABBCC", HexColor.normalize(" aabbcc "))
        assertNull(HexColor.normalize("nope"))
    }

    @Test
    fun customColorsFromMapKeepsOnlyValidNormalizedValues() {
        val colors = CustomColors.fromMap(
            mapOf(
                CustomColorToken.BACKGROUND to "#FFF",
                CustomColorToken.TEXT_MAIN to "xyz",
                CustomColorToken.ASCII to "00ff00",
            )
        )
        assertEquals("#FFFFFF", colors.background)
        assertNull(colors.textMain)
        assertEquals("#00FF00", colors.asciiColor)
    }

    @Test
    fun customColorsFromHexDeltaTreatsThemeValuesAsNoOverride() {
        val base = mapOf(
            CustomColorToken.BACKGROUND to "#000000",
            CustomColorToken.TEXT_MAIN to "#FFFFFF",
            CustomColorToken.ASCII to "#525252",
        )
        assertEquals(CustomColors(), CustomColors.fromHexDelta(base, base))

        val changed = CustomColors.fromHexDelta(
            base,
            base + mapOf(
                CustomColorToken.TEXT_MAIN to "#ff0000",
                CustomColorToken.ASCII to "not-a-color",
            ),
        )
        assertEquals("#FF0000", changed.textMain)
        assertNull(changed.background)
        assertNull(changed.asciiColor)
    }

    @Test
    fun customColorsRoundTrip() {
        val colors = CustomColors(background = "#000000", analysisText = "#123456")
        assertEquals(colors, CustomColors.fromMap(colors.toMap()))
    }

    @Test
    fun uiScaleIsClampedToRange() {
        assertEquals(UserSettings.MIN_UI_SCALE, UserSettings.sanitizeUiScale(0.1f))
        assertEquals(UserSettings.MAX_UI_SCALE, UserSettings.sanitizeUiScale(5f))
        assertEquals(1.1f, UserSettings.sanitizeUiScale(1.1f))
    }

    @Test
    fun uiScaleSnapsToFivePercentGrid() {
        assertEquals(1.0f, UserSettings.sanitizeUiScale(1.02f), 0.0001f)
        assertEquals(0.95f, UserSettings.sanitizeUiScale(0.96f), 0.0001f)
        assertEquals(1.05f, UserSettings.sanitizeUiScale(1.03f), 0.0001f)
    }

    @Test
    fun uiScalePercentIsAlwaysExact() {
        assertEquals(100, UserSettings.uiScalePercent(1f))
        assertEquals(100, UserSettings.uiScalePercent(1.0199999f))
        // Дрейф 1.02/0.96 привязывается к сетке: 102% и 96% невозможны.
        assertEquals(100, UserSettings.uiScalePercent(1.02f))
        assertEquals(95, UserSettings.uiScalePercent(0.96f))
        assertEquals(105, UserSettings.uiScalePercent(1.05f))
        assertEquals(80, UserSettings.uiScalePercent(0.1f))
        assertEquals(140, UserSettings.uiScalePercent(5f))
    }

    @Test
    fun fontFallsBackToMonoForUnknownValue() {
        assertEquals(FainFont.MONO, FainFont.fromStorage(null))
        assertEquals(FainFont.MONO, FainFont.fromStorage("comic"))
        assertEquals(FainFont.SERIF, FainFont.fromStorage("serif"))
    }

    @Test
    fun themeFallsBackToDarkForUnknownValue() {
        assertEquals(FainTheme.DARK, FainTheme.fromStorage(null))
        assertEquals(FainTheme.DARK, FainTheme.fromStorage("unknown"))
        assertEquals(FainTheme.PHOSPHOR, FainTheme.fromStorage("phosphor"))
    }

    @Test
    fun languageDetectionMirrorsWeb() {
        assertEquals(FainLanguage.RU, FainLanguage.fromLocale(Locale.forLanguageTag("uk")))
        assertEquals(FainLanguage.RU, FainLanguage.fromLocale(Locale.forLanguageTag("kk")))
        assertEquals(FainLanguage.ZH, FainLanguage.fromLocale(Locale.CHINESE))
        assertEquals(FainLanguage.EN, FainLanguage.fromLocale(Locale.ENGLISH))
        assertEquals(FainLanguage.EN, FainLanguage.fromLocale(Locale.GERMAN))
        assertEquals(FainLanguage.RU, FainLanguage.fromCode("ru"))
        assertNull(FainLanguage.fromCode("de"))
    }

}
