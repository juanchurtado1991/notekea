package app.notekea.feature.connections.di

import app.notekea.feature.connections.domain.FindMentionsUseCase
import app.notekea.feature.connections.presentation.mentions.NoteMentionsViewModel
import app.notekea.feature.connections.presentation.related.RelatedNotesViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val connectionsModule = module {
    factoryOf(::FindMentionsUseCase)

    viewModel { parameters ->
        RelatedNotesViewModel(vaultPath = parameters.get(), findRelatedNotes = get())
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
