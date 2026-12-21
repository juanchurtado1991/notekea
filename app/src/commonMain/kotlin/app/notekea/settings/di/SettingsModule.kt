package app.notekea.settings.di

import app.notekea.settings.domain.GetDiagnosticsUseCase
import app.notekea.settings.presentation.about.AboutViewModel
import app.notekea.settings.presentation.appearance.AppearanceViewModel
import app.notekea.settings.presentation.files.FilesSettingsViewModel
import app.notekea.settings.presentation.help.SettingsHelpViewModel
import app.notekea.settings.presentation.memory.MemorySettingsViewModel
import app.notekea.settings.presentation.preferences.PreferencesViewModel
import app.notekea.settings.presentation.properties.PropertySettingsViewModel
import app.notekea.settings.presentation.suggestions.SuggestionSettingsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Settings' own sections (General, Appearance, Editor, Files, Suggestions, About) and Ask about Settings. */
val settingsModule = module {
    factoryOf(::GetDiagnosticsUseCase)
    viewModelOf(::AppearanceViewModel)
    viewModelOf(::AboutViewModel)
    viewModelOf(::SettingsHelpViewModel)
    viewModelOf(::PreferencesViewModel)
    viewModelOf(::SuggestionSettingsViewModel)
    viewModelOf(::PropertySettingsViewModel)

    viewModel { parameters ->
        FilesSettingsViewModel(
            reader = get(),
            writer = get(),
            attachmentStore = get(),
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
            attachmentStore = get(),
            preferencesStore = get(),
            localCalendar = get(),
            clock = get(),
            vaultPath = parameters.getOrNull()
        )
    }
}
