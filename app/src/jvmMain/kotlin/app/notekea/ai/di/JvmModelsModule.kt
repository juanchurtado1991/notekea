package app.notekea.ai.di

import app.notekea.ai.data.InstalledModelSetupSource
import app.notekea.ai.data.JvmHardwareProbe
import app.notekea.ai.data.KtorModelDownloader
import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.data.ModelFolder
import app.notekea.ai.data.NioModelStorage
import app.notekea.ai.domain.HardwareProbe
import app.notekea.ai.domain.ModelDownloader
import app.notekea.ai.domain.ModelSetupSource
import app.notekea.ai.domain.ModelStorage
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.platform.data.readCommand
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.PlatformConventions
import io.ktor.client.HttpClient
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
    single {
        ModelFolder(root = Path.of(get<PlatformConventions>().appDataDirectory, MODELS_FOLDER))
    }

    single(qualifier = named<KtorModelDownloader>()) {
        HttpClient(engineFactory = OkHttp) { expectSuccess = false }
    } onClose { it?.close() }

    single<ModelStorage> { NioModelStorage(modelFolder = get(), dispatchers = get()) }

    single<ModelDownloader> {
        KtorModelDownloader(
            client = get(qualifier = named<KtorModelDownloader>()),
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
            folder = get(),
            sharesMemoryWithGpu = get<PlatformConventions>()
                .operatingSystem == OperatingSystem.MACOS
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
