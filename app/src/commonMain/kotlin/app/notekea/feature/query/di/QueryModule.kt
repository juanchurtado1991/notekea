package app.notekea.feature.query.di

import app.notekea.feature.query.data.GhostQueryJsonReader
import app.notekea.feature.query.data.SettingsQueryPreferencesStore
import app.notekea.feature.query.domain.BuildQueryCatalogUseCase
import app.notekea.feature.query.domain.RunQueryUseCase
import app.notekea.feature.query.domain.describe.QueryJsonReader
import app.notekea.feature.query.domain.describe.TranslateQueryUseCase
import app.notekea.feature.query.domain.save.QueryPreferencesStore
import app.notekea.feature.query.domain.save.QueryYaml
import app.notekea.feature.query.domain.save.SaveQueryUseCase
import app.notekea.feature.query.presentation.viewmodel.QueryViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val queryModule = module {
    single<QueryPreferencesStore> {
        SettingsQueryPreferencesStore(settings = get(), queryYaml = get(), dispatchers = get())
    }

    factoryOf(::BuildQueryCatalogUseCase)
    factoryOf(::QueryYaml)
    factoryOf(::RunQueryUseCase)
    factoryOf(::SaveQueryUseCase)
    factoryOf(::TranslateQueryUseCase)
    factory<QueryJsonReader> { GhostQueryJsonReader() }

    viewModel { parameters ->
        QueryViewModel(
            vaultPath = parameters.get(),
            runQuery = get(),
            buildCatalog = get(),
            setProperty = get(),
            saveQuery = get(),
            preferencesStore = get(),
            translateQuery = get(),
            localCalendar = get(),
            clock = get(),
            dispatchers = get(),
            propertyPreferences = get(),
            createNote = get(),
            modelReadiness = get()
        )
    }
}
