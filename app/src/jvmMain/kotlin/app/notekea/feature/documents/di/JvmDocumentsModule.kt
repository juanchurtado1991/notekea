package app.notekea.feature.documents.di

import app.notekea.feature.documents.data.PdfBoxPages
import app.notekea.feature.documents.domain.PdfPages
import org.koin.dsl.module

val jvmDocumentsModule = module {
    single<PdfPages> { PdfBoxPages(dispatchers = get()) }
}
