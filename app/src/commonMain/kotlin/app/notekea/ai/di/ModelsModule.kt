package app.notekea.ai.di

import app.notekea.ai.data.BundledModelCatalogSource
import app.notekea.ai.data.CoroutineModelInstaller
import app.notekea.ai.data.EngineModelReadinessSource
import app.notekea.ai.data.SettingsActiveModelStore
import app.notekea.ai.domain.ActiveModelStore
import app.notekea.ai.domain.DeleteModelUseCase
import app.notekea.ai.domain.ModelCatalogSource
import app.notekea.ai.domain.ModelInstaller
import app.notekea.ai.domain.RecommendModelUseCase
import app.notekea.ai.presentation.ModelDownloadViewModel
import app.notekea.ai.presentation.ModelManagerViewModel
import app.notekea.core.download.domain.DownloadFilesUseCase
import app.notekea.core.llm.domain.ModelReadinessSource
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose

/**
 * The model manager: the bundled catalog, the model in use, the installer, whether it can answer and Settings → AI
 * model.
 */
val modelsModule = module {
    single<ModelCatalogSource> { BundledModelCatalogSource(dispatchers = get()) }
    single<ActiveModelStore> { SettingsActiveModelStore(settings = get(), dispatchers = get()) }

    factory<ModelReadinessSource> {
        EngineModelReadinessSource(llmEngine = get(), models = get(), installer = get())
    }

    // Its coroutines are cancelled with Koin (the Auto-Test starts it once per case).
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
