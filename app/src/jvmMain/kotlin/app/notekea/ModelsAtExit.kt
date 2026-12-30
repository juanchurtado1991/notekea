package app.notekea

import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.feature.ai.data.LlamaLlmEngine
import app.notekea.feature.meetings.data.LlamaSpeechReader
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import org.koin.core.Koin

/**
 * Models leave memory however the process ends: none of those ways stops Koin, and the native exit aborts with a Metal
 * model.
 */
internal object ModelsAtExit {
    // Longer than WindowQuit's wait for the note being typed to be saved, which a halt here would cut.
    private val WAIT = 6.seconds

    fun install(koin: Koin) {
        Runtime.getRuntime().addShutdownHook(
            Thread {
                release(koin.getOrNull(), koin.getOrNull(), koin.getOrNull())
            }
        )
    }

    /**
     * If a reply still runs after waiting, halt the process without the native library's exit, the only clean way left.
     */
    fun release(
        engine: LlamaLlmEngine?,
        embedder: LlamaTextEmbedder?,
        speechReader: LlamaSpeechReader?,
        within: Duration = WAIT,
        halt: () -> Unit = { Runtime.getRuntime().halt(0) }
    ) {
        val isChatFreed = engine?.freed(within) ?: true
        val isEmbedderFreed = embedder?.freed(within) ?: true
        val isSpeechFreed = speechReader?.freed(within) ?: true
        if (!isChatFreed || !isEmbedderFreed || !isSpeechFreed) halt()
    }
}
