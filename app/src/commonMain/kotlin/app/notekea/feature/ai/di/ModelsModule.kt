package app.notekea.feature.ai.di

import app.notekea.core.download.domain.DownloadFilesUseCase
import app.notekea.core.llm.domain.ModelReadinessSource
import app.notekea.feature.ai.data.BundledModelCatalogSource
import app.notekea.feature.ai.data.CoroutineModelInstaller
import app.notekea.feature.ai.data.EngineModelReadinessSource
import app.notekea.feature.ai.data.SettingsActiveModelStore
import app.notekea.feature.ai.domain.ActiveModelStore
import app.notekea.feature.ai.domain.DeleteModelUseCase
import app.notekea.feature.ai.domain.ModelCatalogSource
import app.notekea.feature.ai.domain.ModelInstaller
import app.notekea.feature.ai.domain.RecommendModelUseCase
import app.notekea.feature.ai.presentation.download.ModelDownloadViewModel
import app.notekea.feature.ai.presentation.manager.ModelManagerViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose

val modelsModule = module {
    single<ModelCatalogSource> { BundledModelCatalogSource(dispatchers = get()) }
    single<ActiveModelStore> { SettingsActiveModelStore(settings = get(), dispatchers = get()) }

    factory<ModelReadinessSource> {
        EngineModelReadinessSource(llmEngine = get(), models = get(), installer = get())
    }

    single {
        CoroutineModelInstaller(
            downloadFiles = get(),
            deleteModel = get(),
            catalogSource = get(),
            storage = get(),
            activeModelStore = get(),
            dispatchers = get(),
            clock = get()
        )
    } onClose { it?.close() } bind ModelInstaller::class

    factoryOf(::DownloadFilesUseCase)
    factoryOf(::DeleteModelUseCase)
    factoryOf(::RecommendModelUseCase)
    viewModelOf(::ModelManagerViewModel)
    viewModelOf(::ModelDownloadViewModel)
}
