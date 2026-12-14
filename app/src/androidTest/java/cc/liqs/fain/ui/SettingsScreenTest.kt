package cc.liqs.fain.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cc.liqs.fain.data.local.SettingsStore
import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.data.model.FainTheme
import cc.liqs.fain.data.model.UserSettings
import cc.liqs.fain.ui.settings.SettingsScreen
import cc.liqs.fain.ui.settings.SettingsViewModel
import cc.liqs.fain.ui.theme.FainTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var store: SettingsStore
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSharedPreferences(SettingsStore.PREFS_NAME, 0).edit().clear().commit()
        store = SettingsStore(context, systemLocale = Locale.forLanguageTag("ru"))
        viewModel = SettingsViewModel(store)
    }

    private fun setContent(onBack: () -> Unit = {}) {
        composeRule.setContent {
            FainTheme(settings = UserSettings(language = FainLanguage.RU)) {
                SettingsScreen(settingsViewModel = viewModel, onBack = onBack)
            }
        }
    }

    @Test
    fun changingThemePersistsAndUpdatesTrigger() {
        setContent()
        composeRule.onNodeWithText("монохром").performClick()
        composeRule.onNodeWithText("фосфор").performClick()

        assertEquals(FainTheme.PHOSPHOR, store.load().theme)
        composeRule.onNodeWithText("фосфор").assertIsDisplayed()
    }

    @Test
    fun changingLanguagePersists() {
        setContent()
        composeRule.onNodeWithText("ru // русский").performClick()
        composeRule.onNodeWithText("en // english").performClick()

        assertEquals(FainLanguage.EN, store.load().language)
    }

    @Test
    fun sectionsAreAlwaysExpanded() {
        setContent()
        // «прочее» больше нет: редактор цветов живёт внутри «интерфейса».
        composeRule.onNodeWithText("// пользовательские цвета (в кэше)").assertIsDisplayed()
        composeRule.onNodeWithText("// язык").assertIsDisplayed()
    }

    @Test
    fun colorRowOpensPaletteWithHexField() {
        setContent()
        composeRule.onNodeWithText("// палитра").assertDoesNotExist()

        composeRule.onNodeWithText("фон").performClick()
        composeRule.onNodeWithText("// палитра").assertIsDisplayed()
        composeRule.onNodeWithText("// hex").assertIsDisplayed()

        composeRule.onNodeWithText("готово").performClick()
        composeRule.onNodeWithText("// палитра").assertDoesNotExist()
    }

    @Test
    fun backLinkCallsOnBack() {
        var back = false
        setContent(onBack = { back = true })
        composeRule.onNodeWithText("← назад").performClick()
        assertTrue(back)
    }
}
