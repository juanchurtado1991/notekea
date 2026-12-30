package app.notekea.feature.settings.di

import app.notekea.feature.settings.domain.FindSettingUseCase
import app.notekea.feature.settings.domain.GetDiagnosticsUseCase
import app.notekea.feature.settings.domain.GetSystemDetailsUseCase
import app.notekea.feature.settings.domain.update.CheckForUpdatesUseCase
import app.notekea.feature.settings.presentation.about.AboutViewModel
import app.notekea.feature.settings.presentation.about.update.UpdateViewModel
import app.notekea.feature.settings.presentation.appearance.AppearanceViewModel
import app.notekea.feature.settings.presentation.files.FilesSettingsViewModel
import app.notekea.feature.settings.presentation.help.SettingsHelpViewModel
import app.notekea.feature.settings.presentation.memory.MemorySettingsViewModel
import app.notekea.feature.settings.presentation.preferences.PreferencesViewModel
import app.notekea.feature.settings.presentation.properties.PropertySettingsViewModel
import app.notekea.feature.settings.presentation.suggestions.SuggestionSettingsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val settingsModule = module {
    factoryOf(::GetSystemDetailsUseCase)
    factoryOf(::GetDiagnosticsUseCase)
    factoryOf(::FindSettingUseCase)
    factoryOf(::CheckForUpdatesUseCase)
    viewModelOf(::AppearanceViewModel)
    viewModelOf(::AboutViewModel)
    viewModelOf(::UpdateViewModel)
    viewModelOf(::SettingsHelpViewModel)
    viewModelOf(::PreferencesViewModel)
    viewModelOf(::SuggestionSettingsViewModel)
    viewModelOf(::PropertySettingsViewModel)

    viewModel { parameters ->
        FilesSettingsViewModel(
            reader = get(),
            writer = get(),
            noteScanner = get(),
            localCalendar = get(),
            clock = get(),
            vaultPath = parameters.getOrNull()
        )
    }

    viewModel { parameters ->
        MemorySettingsViewModel(
            noteContentStore = get(),
            noteFileOperations = get(),
            noteTrash = get(),
            noteScanner = get(),
            preferencesStore = get(),
            localCalendar = get(),
            clock = get(),
            vaultPath = parameters.getOrNull()
        )
    }
}
