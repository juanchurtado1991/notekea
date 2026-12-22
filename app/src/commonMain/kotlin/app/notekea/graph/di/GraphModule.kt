package app.notekea.graph.di

import app.notekea.graph.data.SettingsGraphPreferencesStore
import app.notekea.graph.domain.BuildNoteGraphUseCase
import app.notekea.graph.domain.GraphPreferencesStore
import app.notekea.graph.domain.LinkNotesUseCase
import app.notekea.graph.presentation.viewmodel.GraphViewModel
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
