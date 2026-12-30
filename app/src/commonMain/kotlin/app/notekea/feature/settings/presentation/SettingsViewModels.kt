package app.notekea.feature.settings.presentation

import androidx.compose.runtime.Composable
import app.notekea.feature.settings.presentation.about.AboutViewModel
import app.notekea.feature.settings.presentation.about.update.UpdateViewModel
import app.notekea.feature.settings.presentation.appearance.AppearanceViewModel
import app.notekea.feature.settings.presentation.files.FilesSettingsViewModel
import app.notekea.feature.settings.presentation.help.SettingsHelpViewModel
import app.notekea.feature.settings.presentation.memory.MemorySettingsViewModel
import app.notekea.feature.settings.presentation.preferences.PreferencesViewModel
import app.notekea.feature.settings.presentation.properties.PropertySettingsViewModel
import app.notekea.feature.settings.presentation.suggestions.SuggestionSettingsViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

class SettingsViewModels(
    val appearance: AppearanceViewModel,
    val preferences: PreferencesViewModel,
    val files: FilesSettingsViewModel,
    val memory: MemorySettingsViewModel,
    val suggestions: SuggestionSettingsViewModel,
    val properties: PropertySettingsViewModel,
    val about: AboutViewModel,
    val update: UpdateViewModel,
    val help: SettingsHelpViewModel
) {
    companion object {
        @Composable
        fun fromKoin(vaultPath: String?): SettingsViewModels = SettingsViewModels(
            koinViewModel(),
            koinViewModel(),
            koinViewModel(key = "FilesSettings:$vaultPath") { parametersOf(vaultPath) },
            koinViewModel(key = "MemorySettings:$vaultPath") { parametersOf(vaultPath) },
            koinViewModel(),
            koinViewModel(),
            koinViewModel(),
            koinViewModel(),
            koinViewModel()
        )
    }
}
