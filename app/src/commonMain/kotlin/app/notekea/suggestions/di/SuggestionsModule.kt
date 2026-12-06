package app.notekea.suggestions.di

import app.notekea.core.presentation.IntentTrail
import app.notekea.suggestions.data.SettingsSuggestionMarksStore
import app.notekea.suggestions.domain.FindFoldersUseCase
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import app.notekea.suggestions.domain.LinkMentionsUseCase
import app.notekea.suggestions.presentation.FolderLooks
import app.notekea.suggestions.domain.MoveTasksToTodayUseCase
import app.notekea.suggestions.domain.SuggestionMarksStore
import app.notekea.suggestions.presentation.SuggestionsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Suggestions and tips: what the code finds in the notes, each vault's marks, one view model per vault. */
val suggestionsModule = module {
    factoryOf(::FindSuggestionsUseCase)
    factoryOf(::MoveTasksToTodayUseCase)
    factoryOf(::LinkMentionsUseCase)
    factoryOf(::FindFoldersUseCase)

    single<SuggestionMarksStore> {
        SettingsSuggestionMarksStore(settings = get(), dispatchers = get())
    }

    viewModel { parameters ->
        SuggestionsViewModel(
            vaultPath = parameters.get(),
            findSuggestions = get(),
            moveTasksToToday = get(),
            linkMentions = get(),
            folders = FolderLooks(findFolders = get()),
            marksStore = get(),
            preferencesStore = get(),
            noteTextCache = get(),
            vaultSettingsReader = get(),
            clock = get(),
            localCalendar = get(),
            dispatchers = get(),
            steps = IntentTrail.steps
        )
    }
}
