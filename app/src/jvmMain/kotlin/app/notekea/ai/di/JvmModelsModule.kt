package app.notekea.ai.di

import app.notekea.ai.data.InstalledModelSetupSource
import app.notekea.ai.data.JvmHardwareProbe
import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.HardwareProbe
import app.notekea.ai.domain.ModelSetupSource
import app.notekea.core.download.data.DownloadFolder
import app.notekea.core.download.data.KtorFileDownloader
import app.notekea.core.download.data.NioDownloadStorage
import app.notekea.core.download.domain.DownloadStorage
import app.notekea.core.download.domain.FileDownloader
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.platform.data.readCommand
import app.notekea.core.platform.domain.PlatformConventions
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose
import java.nio.file.Path

/**
 * The desktop side of the model manager: the `models` folder of the app data, downloads with Ktor on OkHttp, the
 * hardware read from the JVM and the chat model on java-llama.cpp.
 */
val jvmModelsModule = module {
    // The models' own folder, the only one Koin gives: what else is downloaded makes its own.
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

    single<HardwareProbe> {
        JvmHardwareProbe(
            operatingSystem = get<PlatformConventions>().operatingSystem,
            readCommand = ::readCommand,
            dispatchers = get()
        )
    }

    single<ModelSetupSource> {
        InstalledModelSetupSource(
            activeModelStore = get(),
            catalogSource = get(),
            storage = get(),
            hardwareProbe = get(),
            folder = get()
        )
    }

    // Closed with Koin, so the model's memory does not outlive it (the Auto-Test starts Koin once per case).
    single {
        LlamaLlmEngine(
            setupSource = get(),
            nativeFolder = Path
                .of(get<PlatformConventions>().appDataDirectory, NATIVE_FOLDER)
                .toString(),
            dispatchers = get()
        )
    } onClose { it?.close() } bind LlmEngine::class
}

private const val MODELS_FOLDER = "models"
private const val NATIVE_FOLDER = "natives"
