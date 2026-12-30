package app.notekea.feature.suggestions.di

import app.notekea.core.common.time.days
import app.notekea.core.ui.mvi.IntentTrail
import app.notekea.feature.suggestions.data.SettingsSuggestionMarksStore
import app.notekea.feature.suggestions.domain.FindSuggestionsUseCase
import app.notekea.feature.suggestions.domain.FolderChoice
import app.notekea.feature.suggestions.domain.ModelLooks
import app.notekea.feature.suggestions.domain.MoveTasksToTodayUseCase
import app.notekea.feature.suggestions.domain.SuggestionMarksStore
import app.notekea.feature.suggestions.domain.facts.FactCheck
import app.notekea.feature.suggestions.domain.facts.FactLines
import app.notekea.feature.suggestions.presentation.SuggestionsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val suggestionsModule = module {
    factoryOf(::FindSuggestionsUseCase)
    factoryOf(::MoveTasksToTodayUseCase)
    factoryOf(::FactLines)
    factoryOf(::FactCheck)
    factoryOf(::FolderChoice)

    factoryOf(::ModelLooks)

    single<SuggestionMarksStore> {
        SettingsSuggestionMarksStore(settings = get(), dispatchers = get())
    }

    viewModel { parameters ->
        SuggestionsViewModel(
            vaultPath = parameters.get(),
            findSuggestions = get(),
            moveTasksToToday = get(),
            linkMention = get(),
            modelLooks = get(),
            marksStore = get(),
            preferencesStore = get(),
            noteTextCache = get(),
            vaultSettingsReader = get(),
            days = days(clock = get(), localCalendar = get()),
            dispatchers = get(),
            steps = IntentTrail.steps
        )
    }
}
