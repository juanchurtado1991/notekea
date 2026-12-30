package app.notekea.core.embedding.di

import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.SystemEnvironment
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose
import java.nio.file.Path

val embeddingModule = module {
    single {
        LlamaTextEmbedder(
            modelPath = Path
                .of(
                    get<SystemEnvironment>().resourcesFolder,
                    LlamaTextEmbedder.MODEL_FOLDER,
                    LlamaTextEmbedder.MODEL_FILE
                ).toString(),
            nativeFolder = Path
                .of(get<PlatformConventions>().appDataDirectory, NATIVE_FOLDER)
                .toString()
        )
    } onClose { it?.close() } bind TextEmbedder::class
}

private const val NATIVE_FOLDER = "natives"
