package app.notekea.documents.di

import app.notekea.documents.presentation.DocumentViewerViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Documents: each one's read-only tab. */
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
