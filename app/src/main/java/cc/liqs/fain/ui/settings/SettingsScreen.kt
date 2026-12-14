package cc.liqs.fain.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.liqs.fain.R
import cc.liqs.fain.data.model.CustomColorToken
import cc.liqs.fain.data.model.CustomColors
import cc.liqs.fain.data.model.FainLanguage
import cc.liqs.fain.data.model.FainTheme
import cc.liqs.fain.data.model.HexColor
import cc.liqs.fain.data.model.UserSettings
import cc.liqs.fain.ui.components.AccordionSection
import cc.liqs.fain.ui.components.TermButton
import cc.liqs.fain.ui.components.TermCombobox
import cc.liqs.fain.ui.i18n.SettingsStrings
import cc.liqs.fain.ui.theme.LocalFainColors
import cc.liqs.fain.ui.theme.LocalFainStrings
import kotlinx.coroutines.delay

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

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 64.dp, bottom = 56.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "sections") {
                Column(Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    AccordionSection(
                        title = sectionStrings.interfaceSection,
                        expanded = UserSettings.SECTION_INTERFACE in settings.accordionSections,
                        onToggle = { settingsViewModel.toggleSection(UserSettings.SECTION_INTERFACE) },
                    ) {
                        TermCombobox(
                            label = sectionStrings.themeLabel,
                            options = FainTheme.entries.map { it to sectionStrings.themes.getValue(it) },
                            selected = settings.theme,
                            onSelect = { theme -> settingsViewModel.update { it.copy(theme = theme) } },
                        )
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

                    AccordionSection(
                        title = sectionStrings.languageSection,
                        expanded = UserSettings.SECTION_LANGUAGE in settings.accordionSections,
                        onToggle = { settingsViewModel.toggleSection(UserSettings.SECTION_LANGUAGE) },
                    ) {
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

                    AccordionSection(
                        title = sectionStrings.otherSection,
                        expanded = UserSettings.SECTION_OTHER in settings.accordionSections,
                        onToggle = { settingsViewModel.toggleSection(UserSettings.SECTION_OTHER) },
                    ) {
                        CustomColorsEditor(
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
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.panelBg)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = sectionStrings.backToFeed,
                color = colors.textDim,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.clickable(onClick = onBack).padding(4.dp),
            )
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

@Composable
private fun CustomColorsEditor(
    custom: CustomColors,
    strings: SettingsStrings,
    onApply: (CustomColors) -> Unit,
    onReset: () -> Unit,
) {
    val colors = LocalFainColors.current
    var values by remember(custom) { mutableStateOf(custom.toMap()) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(saved) {
        if (saved) {
            delay(900)
            saved = false
        }
    }

    Text(
        text = strings.customColorsLabel,
        color = colors.textDim,
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        letterSpacing = 1.5.sp,
    )
    Text(
        text = strings.customColorsHint,
        color = colors.textDim,
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
    )

    CustomColorToken.entries.forEach { token ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.colorLabels[token] ?: token.name.lowercase(),
                color = colors.textMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            val raw = values[token].orEmpty()
            val isValid = raw.isBlank() || HexColor.normalize(raw) != null
            BasicTextField(
                value = raw,
                onValueChange = { values = values + (token to it) },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    color = colors.textMain,
                    textAlign = TextAlign.End,
                ),
                modifier = Modifier
                    .width(130.dp)
                    .background(colors.analysisBg)
                    .border(1.dp, if (isValid) colors.borderSubtle else colors.textMain)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }

    Row(
        modifier = Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TermButton(
            text = if (saved) strings.savedToast else strings.applyColors,
            active = true,
            onClick = {
                onApply(CustomColors.fromMap(values))
                saved = true
            },
        )
        TermButton(
            text = strings.resetColors,
            onClick = {
                values = emptyMap()
                onReset()
            },
        )
    }
}
