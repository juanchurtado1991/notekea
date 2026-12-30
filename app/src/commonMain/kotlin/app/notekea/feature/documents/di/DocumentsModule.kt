package app.notekea.feature.documents.di

import app.notekea.feature.documents.presentation.DocumentViewerViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val documentsModule = module {
    viewModel { parameters ->
        DocumentViewerViewModel(
            vaultPath = parameters.get(),
            path = parameters.get(),
            reader = get(),
            pdfPages = get(),
            fileOpener = get(),
            dispatchers = get()
        )
    }
}
