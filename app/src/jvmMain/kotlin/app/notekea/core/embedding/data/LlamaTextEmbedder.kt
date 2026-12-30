package app.notekea.core.embedding.data

import app.notekea.core.common.Outcome
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.llm.data.LlamaParameters
import co.touchlab.kermit.Logger
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executors
import kotlin.coroutines.coroutineContext
import kotlin.math.sqrt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import net.ladenthin.llama.LlamaModel

/** One thread for the model keeps glibc from piling up freed memory per thread. */
class LlamaTextEmbedder(
    private val modelPath: String,
    private val nativeFolder: String,
    private val idleMillis: Long = IDLE_MILLIS
) : TextEmbedder,
    AutoCloseable {
    private val logger = Logger.withTag(LOG_TAG)
    private val mutex = Mutex()
    private val modelThread = Executors
        .newSingleThreadExecutor {
            Thread(it, THREAD_NAME).apply { isDaemon = true }
        }.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + modelThread)

    @Volatile
    private var model: LlamaModel? = null
    private var release: Job? = null

    // Includes the engine version: a new llama.cpp changes vectors slightly, so notes are reindexed.
    override val modelId: String = "$MODEL_FILE/$ENGINE_VERSION"

    override val dimensions: Int = DIMENSIONS

    override val maxTokens: Int = CONTEXT_TOKENS - SPECIAL_TOKENS

    val isLoaded: Boolean get() = model != null

    val isClosed: Boolean get() = !scope.isActive

    override suspend fun embed(texts: List<String>): Outcome<List<FloatArray>, EmbeddingError> = withContext(
        modelThread
    ) {
        mutex.withLock {
            release?.cancel()

            try {
                embedAll(texts)
            } finally {
                releaseWhenIdle()
            }
        }
    }

    override fun close() {
        freed(CLOSE_WAIT)
    }

    /** False when a call still held the model, which must not be loaded when the process ends. */
    fun freed(within: Duration): Boolean {
        scope.cancel()

        val isGone = runBlocking {
            withTimeoutOrNull(within) {
                mutex.withLock { unload() }
                true
            }
        } ?: false

        if (isGone) modelThread.close()

        return isGone
    }

    private fun releaseWhenIdle() {
        if (isClosed) return unload()

        release = scope.launch {
            delay(idleMillis)
            mutex.withLock { unload() }
        }
    }

    private suspend fun embedAll(texts: List<String>): Outcome<List<FloatArray>, EmbeddingError> = try {
        val loaded = model ?: load()
            ?: return Outcome.Failure(EmbeddingError.ModelMissing(modelPath))

        val vectors = ArrayList<FloatArray>(texts.size)

        texts.forEach { text ->
            coroutineContext.ensureActive()
            val tokens = loaded.encode(text).size
            if (tokens > maxTokens) return Outcome.Failure(EmbeddingError.TextTooLong(tokens))
            vectors += normalized(loaded.embed(text))
        }

        Outcome.Success(vectors)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (exception: RuntimeException) {
        logger.e(exception) { ENGINE_FAILED_MESSAGE }
        Outcome.Failure(EmbeddingError.EngineFailed)
    } catch (error: LinkageError) {
        logger.e(error) { ENGINE_FAILED_MESSAGE }
        Outcome.Failure(EmbeddingError.EngineFailed)
    }

    private fun load(): LlamaModel? {
        if (!Files.isRegularFile(Path.of(modelPath))) return null

        LlamaParameters.extractTo(nativeFolder)

        // Always CPU: vectors stay as indexed, and the GPU is left to the chat model.
        val parameters = LlamaParameters
            .of(modelPath = modelPath, isOnGpu = false)
            .enableEmbedding()
            .setGpuLayers(0)
            .setCtxSize(CONTEXT_TOKENS)
            .setBatchSize(CONTEXT_TOKENS)
            .setUbatchSize(CONTEXT_TOKENS)

        return LlamaModel(parameters).also { model = it }
    }

    private fun unload() {
        model?.close()
        model = null
    }

    private fun normalized(vector: FloatArray): FloatArray {
        val length = sqrt(vector.sumOf { (it * it).toDouble() }).toFloat()

        return FloatArray(vector.size) {
            vector[it] / length
        }
    }

    companion object {
        const val MODEL_FILE = "granite-embedding-107m-multilingual-Q8_0.gguf"
        const val MODEL_FOLDER = "models"

        private const val ENGINE_VERSION = "llama.cpp-b11968"
        private const val CONTEXT_TOKENS = 512
        private val CLOSE_WAIT = 2.seconds
        private const val DIMENSIONS = 384

        // The model adds a token at each end of every text, inside its context.
        private const val SPECIAL_TOKENS = 2
        private const val IDLE_MILLIS = 3 * 60_000L
        private const val THREAD_NAME = "notekea-embedding-model"
        private const val LOG_TAG = "LlamaTextEmbedder"
        private const val ENGINE_FAILED_MESSAGE = "The embedding model failed"
    }
}
