package cc.liqs.fain.model

import cc.liqs.fain.data.model.CustomColorToken
import cc.liqs.fain.data.model.CustomColors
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
    fun customColorsRoundTrip() {
        val colors = CustomColors(background = "#000000", analysisText = "#123456")
        assertEquals(colors, CustomColors.fromMap(colors.toMap()))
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

    @Test
    fun sectionsAreSanitizedAndDefaultToInterface() {
        assertEquals(setOf("interface"), UserSettings.sanitizeSections(emptySet()))
        assertEquals(setOf("interface"), UserSettings.sanitizeSections(setOf("bogus")))
        assertEquals(
            setOf("language", "other"),
            UserSettings.sanitizeSections(setOf("language", "other", "bogus")),
        )
    }
}
