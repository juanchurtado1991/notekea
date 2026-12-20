package app.notekea.suggestions.di

import app.notekea.core.presentation.IntentTrail
import app.notekea.suggestions.data.SettingsSuggestionMarksStore
import app.notekea.suggestions.domain.FactCheck
import app.notekea.suggestions.domain.FactLines
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import app.notekea.suggestions.domain.FolderChoice
import app.notekea.suggestions.domain.LinkMentionsUseCase
import app.notekea.suggestions.domain.ModelLooks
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
    factoryOf(::FactLines)
    factoryOf(::FactCheck)
    factoryOf(::FolderChoice)

    // A new one for each view model: it keeps what the model said of that vault.
    factoryOf(::ModelLooks)

    single<SuggestionMarksStore> {
        SettingsSuggestionMarksStore(settings = get(), dispatchers = get())
    }

    viewModel { parameters ->
        SuggestionsViewModel(
            vaultPath = parameters.get(),
            findSuggestions = get(),
            moveTasksToToday = get(),
            linkMentions = get(),
            modelLooks = get(),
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
