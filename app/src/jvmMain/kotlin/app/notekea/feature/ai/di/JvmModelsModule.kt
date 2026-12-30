package app.notekea.feature.ai.di

import app.notekea.core.download.data.DownloadFolder
import app.notekea.core.download.data.KtorFileDownloader
import app.notekea.core.download.data.NioDownloadStorage
import app.notekea.core.download.domain.DownloadStorage
import app.notekea.core.download.domain.FileDownloader
import app.notekea.core.llm.data.LlamaDevices
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelTurn
import app.notekea.core.platform.data.readCommand
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.ai.data.InstalledModelSetupSource
import app.notekea.feature.ai.data.JvmHardwareProbe
import app.notekea.feature.ai.data.LlamaLlmEngine
import app.notekea.feature.ai.domain.HardwareProbe
import app.notekea.feature.ai.domain.ModelSetupSource
import java.nio.file.Path
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose

val jvmModelsModule = module {
    single {
        DownloadFolder(root = Path.of(get<PlatformConventions>().appDataDirectory, MODELS_FOLDER))
    }

    single(qualifier = named<KtorFileDownloader>()) {
        KtorFileDownloader.client()
    } onClose { it?.close() }

    single<DownloadStorage> { NioDownloadStorage(folderOnDisk = get(), dispatchers = get()) }

    single<FileDownloader> {
        KtorFileDownloader(
            client = get(qualifier = named<KtorFileDownloader>()),
            folder = get(),
            dispatchers = get()
        )
    }

    single(qualifier = named(NATIVE_FOLDER)) {
        Path.of(get<PlatformConventions>().appDataDirectory, NATIVE_FOLDER).toString()
    }

    single {
        JvmHardwareProbe(
            operatingSystem = get<PlatformConventions>().operatingSystem,
            readCommand = ::readCommand,
            isGpuUsable = { LlamaDevices.hasGpu(nativeFolder = get(qualifier = named(NATIVE_FOLDER))) },
            dispatchers = get()
        )
    } bind HardwareProbe::class

    singleOf(::ModelTurn)

    single<ModelSetupSource> {
        InstalledModelSetupSource(
            activeModelStore = get(),
            catalogSource = get(),
            storage = get(),
            hardwareProbe = get(),
            folder = get(),
            recommendModel = get()
        )
    }

    single {
        LlamaLlmEngine(
            setupSource = get(),
            nativeFolder = get(qualifier = named(NATIVE_FOLDER)),
            dispatchers = get(),
            turn = get()
        )
    } onClose { it?.close() } bind LlmEngine::class
}

private const val MODELS_FOLDER = "models"
private const val NATIVE_FOLDER = "natives"
