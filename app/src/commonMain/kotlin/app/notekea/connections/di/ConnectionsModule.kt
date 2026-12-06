package app.notekea.connections.di

import app.notekea.connections.domain.FindMentionsUseCase
import app.notekea.connections.presentation.NoteMentionsViewModel
import app.notekea.connections.presentation.RelatedNotesViewModel
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Related notes and mentions, shown in the inspector.
 */
val connectionsModule = module {
    factoryOf(::FindRelatedNotesUseCase)
    factoryOf(::FindMentionsUseCase)

    viewModel { parameters ->
        RelatedNotesViewModel(
            vaultPath = parameters.get(),
            findRelatedNotes = get()
        )
    }

    viewModel { parameters ->
        NoteMentionsViewModel(
            vaultPath = parameters.get(),
            findMentions = get(),
            linkMention = get(),
            noteTextCache = get(),
            dispatchers = get()
        )
    }
}
