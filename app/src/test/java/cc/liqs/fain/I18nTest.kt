package cc.liqs.fain

import cc.liqs.fain.data.model.CustomColorToken
import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.data.model.FainTheme
import cc.liqs.fain.domain.TimeBuckets
import cc.liqs.fain.ui.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class I18nTest {

    @Test
    fun everyLanguageHasCompleteDictionaries() {
        FainLanguage.entries.forEach { language ->
            val strings = stringsFor(language)
            val settings = strings.settings

            listOf(
                strings.feedTitle, strings.settingsAria, strings.syncing, strings.allRead,
                strings.emptyFeed, strings.updated, strings.aiAnalysis, strings.analysisUnavailable,
                strings.clickToMarkRead, strings.source, strings.allNews, strings.bookmarks,
                strings.noBookmarks, strings.markReadAction, strings.bookmarkAction, strings.share,
                settings.title, settings.backToFeed,
                settings.langLabel, settings.themeLabel, settings.interfaceSection,
                settings.languageSection, settings.asciiLabel, settings.uiScaleLabel, settings.fontLabel,
                settings.asciiOn, settings.asciiOff, settings.customColorsLabel,
                settings.customColorsHint, settings.applyColors, settings.resetColors,
                settings.savedToast, settings.paletteTitle, settings.pickerDone,
                settings.pickerClear, settings.pickerHexLabel, settings.pushLabel,
                settings.pushEnable, settings.pushNoDistributor, settings.pushNoEndpoint,
                settings.pushCopy, settings.pushCopied, settings.pushRegister, settings.pushHint,
                strings.time.justNow,
            ).forEach { value ->
                assertTrue("[$language] пустая строка", value.isNotBlank())
            }

            TimeBuckets.Bucket.entries.forEach { bucket ->
                assertTrue("[$language] нет бакета $bucket", strings.bucketLabel(bucket).isNotBlank())
                assertTrue(strings.buckets.containsKey(bucket))
            }
            FainTheme.entries.forEach { theme ->
                assertTrue("[$language] нет темы $theme", settings.themes[theme]?.isNotBlank() == true)
            }
            cc.liqs.fain.data.model.FainFont.entries.forEach { font ->
                assertTrue("[$language] нет шрифта $font", settings.fonts[font]?.isNotBlank() == true)
            }
            CustomColorToken.entries.forEach { token ->
                assertTrue("[$language] нет подписи цвета $token", settings.colorLabels[token]?.isNotBlank() == true)
            }
            assertTrue(strings.newItemsForms.isNotEmpty())
            assertTrue(strings.time.minutes.isNotEmpty())
            assertTrue(strings.time.hours.isNotEmpty())
            assertTrue(strings.time.days.isNotEmpty())
        }
    }

    @Test
    fun russianPluralFormsHaveThreeEntries() {
        val ru = stringsFor(FainLanguage.RU)
        assertEquals(3, ru.time.minutes.size)
        assertEquals(3, ru.time.hours.size)
        assertEquals(3, ru.time.days.size)
    }

    @Test
    fun tagsAreLocalizedAndUnknownTagsPassThrough() {
        assertEquals("#release", stringsFor(FainLanguage.EN).tagLabel("#релиз"))
        assertEquals("#发布", stringsFor(FainLanguage.ZH).tagLabel("release"))
        assertEquals("#релиз", stringsFor(FainLanguage.RU).tagLabel("#релиз"))
        assertEquals("custom", stringsFor(FainLanguage.RU).tagLabel("custom"))
    }
}
