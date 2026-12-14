package cc.liqs.fain.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cc.liqs.fain.data.local.SettingsStore
import cc.liqs.fain.data.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsViewModel(private val store: SettingsStore) : ViewModel() {

    private val _settings = MutableStateFlow(store.load())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    fun update(transform: (UserSettings) -> UserSettings) {
        val next = transform(_settings.value).let {
            it.copy(accordionSections = UserSettings.sanitizeSections(it.accordionSections))
        }
        store.save(next)
        _settings.value = next
    }

    fun toggleSection(id: String) {
        update { current ->
            val sections = if (id in current.accordionSections) {
                current.accordionSections - id
            } else {
                current.accordionSections + id
            }
            current.copy(accordionSections = sections)
        }
    }

    companion object {
        fun factory(store: SettingsStore) = viewModelFactory {
            initializer { SettingsViewModel(store) }
        }
    }
}
