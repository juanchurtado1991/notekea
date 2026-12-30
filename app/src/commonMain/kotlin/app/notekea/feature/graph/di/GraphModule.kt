package app.notekea.feature.graph.di

import app.notekea.feature.graph.data.SettingsGraphPreferencesStore
import app.notekea.feature.graph.domain.BuildNoteGraphUseCase
import app.notekea.feature.graph.domain.GraphPreferencesStore
import app.notekea.feature.graph.domain.LinkNotesUseCase
import app.notekea.feature.graph.presentation.viewmodel.GraphViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val graphModule = module {
    single<GraphPreferencesStore> {
        SettingsGraphPreferencesStore(settings = get(), dispatchers = get())
    }

    factoryOf(::BuildNoteGraphUseCase)
    factoryOf(::LinkNotesUseCase)

    viewModel { parameters ->
        GraphViewModel(
            vaultPath = parameters.get(),
            buildNoteGraph = get(),
            findRelatedNotes = get(),
            linkNotes = get(),
            applyLinkUpdates = get(),
            fuzzyMatcher = get(),
            noteTextCache = get(),
            markdownLineStripper = get(),
            preferencesStore = get(),
            dispatchers = get()
        )
    }
}
