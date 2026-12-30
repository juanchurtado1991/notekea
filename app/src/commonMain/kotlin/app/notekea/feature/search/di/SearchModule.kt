package app.notekea.feature.search.di

import app.notekea.feature.search.data.SqlDelightIndexStateStore
import app.notekea.feature.search.domain.SearchNoteContentUseCase
import app.notekea.feature.search.domain.SearchNotesUseCase
import app.notekea.feature.search.domain.SearchPassagesUseCase
import app.notekea.feature.search.domain.index.IndexStateStore
import app.notekea.feature.search.domain.index.IndexVaultUseCase
import app.notekea.feature.search.domain.index.PlanIndexUseCase
import app.notekea.feature.search.presentation.index.SearchIndexViewModel
import app.notekea.feature.search.presentation.switcher.QuickSwitcherViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val searchModule = module {
    single<IndexStateStore> { SqlDelightIndexStateStore(database = get(), dispatchers = get()) }

    factoryOf(::PlanIndexUseCase)
    factoryOf(::IndexVaultUseCase)

    viewModel { parameters ->
        SearchIndexViewModel(
            vaultPath = parameters.get(),
            indexVault = get(),
            vectorIndex = get(),
            indexStateStore = get(),
            describeElapsedTime = get(),
            clock = get()
        )
    }

    factoryOf(::SearchNoteContentUseCase)
    factoryOf(::SearchPassagesUseCase)
    factoryOf(::SearchNotesUseCase)

    viewModel { parameters ->
        QuickSwitcherViewModel(
            vaultPath = parameters.get(),
            searchNotes = get(),
            searchNoteContent = get(),
            searchPassages = get(),
            dispatchers = get()
        )
    }
}
