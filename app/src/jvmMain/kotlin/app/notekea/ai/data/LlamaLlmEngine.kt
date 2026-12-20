package app.notekea.ai.data

import app.notekea.ai.domain.ModelSetup
import app.notekea.ai.domain.ModelSetupSource
import app.notekea.ai.domain.ModelSize
import app.notekea.core.data.LlamaParameters
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.llm.domain.ModelTier
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import net.ladenthin.llama.LlamaModel
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * [LlmEngine] on java-llama.cpp: the model in use ([setupSource]) and the reranker load on the first call and leave
 * after [idleMillis] with no reply running. On the CPU the weights are read without mmap (3.0: 24–31 % less memory),
 * on the GPU every layer is there; the native library goes to [nativeFolder], not `/tmp`.
 */
class LlamaLlmEngine(
    private val setupSource: ModelSetupSource,
    private val nativeFolder: String,
    private val dispatchers: AppDispatchers,
    private val idleMillis: Long = IDLE_MILLIS
) : LlmEngine,
    AutoCloseable {
    private val logger = Logger.withTag(tag = LOG_TAG)
    private val mutex = Mutex()
    private val scope = CoroutineScope(context = SupervisorJob() + dispatchers.io)
    private var loaded: LoadedLlama? = null
    private var users = 0
    private var release: Job? = null

    @Volatile
    private var isClosing = false

    /** Whether a model is in memory now. */
    val isLoaded: Boolean get() = loaded != null

    override fun generate(
        messages: List<ChatMessage>,
        options: GenerationOptions
    ): Flow<String> = channelFlow {
        withModels { models ->
            val tokens = withContext(context = dispatchers.io) {
                tokensOf(models = models, messages = messages, options = options)
            }

            withRoom(models = models, tokens = tokens) {
                generated(models = models, messages = messages, options = options)
            }
        }
    }

    // The reply's pieces sent as the model writes them; a JSON reply without the fence the model may put around it.
    private suspend fun ProducerScope<String>.generated(
        models: LoadedLlama,
        messages: List<ChatMessage>,
        options: GenerationOptions
    ) {
        withContext(context = dispatchers.io) {
            val reply = models.chat.generateChat(
                ChatParameters.inferenceOf(messages = messages, options = options)
            )

            val pieces = reply.iterator()
            val fence = options.jsonSchema?.let { JsonFence() }

            try {
                while (pieces.hasNext()) {
                    coroutineContext.ensureActive()
                    val piece = pieces.next().text
                    val text = fence?.taken(piece = piece) ?: piece
                    if (text.isNotEmpty()) send(element = text)
                }

                fence
                    ?.ended()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { send(element = it) }
            } finally {
                // A cancelled collector stops the model instead of letting it write to the end.
                pieces.cancel()
                reply.close()
            }
        }
    }

    override suspend fun readiness(): Outcome<LlmModelInfo, LlmError> =
        when (val found = setupSource.current()) {
            is Outcome.Success -> {
                Outcome.Success(
                    value = LlmModelInfo(
                        tier = TIERS.getValue(found.value.size),
                        contextTokens = found.value.contextTokens * found.value.slots
                    )
                )
            }

            is Outcome.Failure -> {
                found
            }
        }

    override suspend fun countTokens(text: String): Int = try {
        withModels { models ->
            withContext(context = dispatchers.io) { models.chat.encode(text).size }
        }
    } catch (_: LlmException) {
        (text.length + CHARS_PER_TOKEN - 1) / CHARS_PER_TOKEN
    }

    // What a call takes of the context: its messages as the model counts them, the template's own tokens around
    // each, and the reply it may write.
    private fun tokensOf(
        models: LoadedLlama,
        messages: List<ChatMessage>,
        options: GenerationOptions
    ): Int = messages.sumOf {
        models.chat.encode(it.text).size + MESSAGE_TOKENS
    } + options.maxTokens

    override suspend fun rerank(
        query: String,
        texts: List<String>
    ): Outcome<List<Float>, LlmError> = try {
        withModels { models ->
            // It waits for a slot as a reply does, its tokens in the reranker's own context.
            withRoom(models = models, tokens = 0) {
                withContext(context = dispatchers.io) {
                    reranked(models = models, query = query, texts = texts)
                }
            }
        }
    } catch (exception: LlmException) {
        Outcome.Failure(error = exception.error)
    }

    private fun reranked(
        models: LoadedLlama,
        query: String,
        texts: List<String>
    ): Outcome<List<Float>, LlmError> {
        val fitted = texts.map { text ->
            RerankText
                .fitted(query = query, text = text, context = ChatParameters.RERANKER_CONTEXT) {
                    models.reranker.encode(it).size
                }
        }

        val json = models.reranker.handleRerank(query, *fitted.toTypedArray())
        return Outcome.Success(value = RerankScores.parse(json = json, count = texts.size))
    }

    /** Lets the model go now, waiting a moment for a reply still running ([freed] says whether it left). */
    override fun close() {
        freed(within = CLOSE_WAIT)
    }

    /**
     * Lets the model go for good, waiting up to [within] for the replies still running to end, and takes no new one.
     * False when a reply was still using it: the caller must not let the process run the native library's own exit,
     * which aborts with a model on Metal (the crash at quit, code review of 2026-11-13).
     */
    fun freed(within: Duration): Boolean {
        isClosing = true
        scope.cancel()

        return runBlocking {
            withTimeoutOrNull(timeout = within) {
                while (true) {
                    val isGone = mutex.withLock {
                        if (users == 0) unload()
                        users == 0
                    }

                    if (isGone) break
                    delay(duration = CLOSE_POLL)
                }

                true
            }
        } ?: false
    }

    /**
     * Runs [block] with the models loaded; fails with [LlmException] when they cannot load, or when the model fails
     * while it writes.
     */
    private suspend fun <T> withModels(block: suspend (LoadedLlama) -> T): T {
        if (isClosing) throw LlmException(error = LlmError.EngineFailed)

        val models = mutex.withLock {
            release?.cancel()
            users++

            try {
                current()
            } catch (exception: Throwable) {
                users--
                releaseWhenIdle()
                throw exception
            }
        }

        try {
            return block(models)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: LlmException) {
            throw exception
        } catch (exception: RuntimeException) {
            // java-llama.cpp's LlamaException and its kin: the model failed while it wrote.
            logger.e(throwable = exception) { ENGINE_FAILED_MESSAGE }
            throw LlmException(error = LlmError.EngineFailed)
        } finally {
            // Not cancellable: a reply stopped while another waits for the lock would never give its use back, and
            // the model would then never leave memory nor change (code review, 2026-11-13).
            withContext(context = NonCancellable) {
                mutex.withLock {
                    users--
                    releaseWhenIdle()
                }
            }
        }
    }

    // [block] once its [tokens] have room in the context beside the calls running; a call longer than the whole
    // context fails.
    private suspend fun <T> withRoom(models: LoadedLlama, tokens: Int, block: suspend () -> T): T {
        if (!models.room.fits(tokens = tokens)) {
            logger.e {
                TOO_LONG_MESSAGE + tokens
            }

            throw LlmException(error = LlmError.EngineFailed)
        }

        return models.room.withRoom(tokens = tokens, block = block)
    }

    /** The models of the setup in use, loaded now if needed; the ones loaded stay while other replies run. */
    private suspend fun current(): LoadedLlama {
        val setup = when (val found = setupSource.current()) {
            is Outcome.Success -> found.value
            is Outcome.Failure -> throw LlmException(error = found.error)
        }

        val models = loaded
        if (models != null && (models.setup == setup || users > 1)) return models
        unload()

        // Loaded and kept in one step that a Stop cannot cut: a model loaded for a caller that left would stay in
        // memory with nobody to close it, and the next message would load a second one.
        return withContext(context = dispatchers.io + NonCancellable) {
            load(setup = setup).also { loaded = it }
        }
    }

    private fun load(setup: ModelSetup): LoadedLlama {
        LlamaParameters.extractTo(nativeFolder = nativeFolder)

        return try {
            val chat = LlamaModel(ChatParameters.chatOf(setup = setup))

            val reranker = try {
                LlamaModel(ChatParameters.rerankerOf(setup = setup))
            } catch (exception: RuntimeException) {
                chat.close()
                throw exception
            }

            LoadedLlama(setup = setup, chat = chat, reranker = reranker)
        } catch (exception: RuntimeException) {
            logger.e(throwable = exception) { LOAD_FAILED_MESSAGE }
            throw LlmException(error = LlmError.EngineFailed)
        } catch (error: LinkageError) {
            // The native library does not load on this system.
            logger.e(throwable = error) { LOAD_FAILED_MESSAGE }
            throw LlmException(error = LlmError.EngineFailed)
        }
    }

    private fun releaseWhenIdle() {
        if (users > 0) return
        if (!scope.isActive) return unload()

        release = scope.launch {
            delay(timeMillis = idleMillis)

            mutex.withLock {
                if (users == 0) unload()
            }
        }
    }

    private fun unload() {
        loaded?.close()
        loaded = null
    }

    companion object {
        /** Five minutes without a reply, then the model leaves memory (3.2). */
        const val IDLE_MILLIS = 5 * 60_000L

        // Closing with Koin (a case of the Auto-Test ending) waits this long for a reply; quitting waits longer.
        private val CLOSE_WAIT = 2.seconds
        private val CLOSE_POLL = 50.milliseconds

        val TIERS = mapOf(
            ModelSize.COMPACT to ModelTier.COMPACT,
            ModelSize.STANDARD to ModelTier.STANDARD,
            ModelSize.LARGE to ModelTier.LARGE,
            ModelSize.LARGEST to ModelTier.LARGEST
        )

        // The chat template's tokens around a message, and the estimate of a text's tokens with no model to count.
        private const val MESSAGE_TOKENS = 8
        private const val CHARS_PER_TOKEN = 4
        private const val TOO_LONG_MESSAGE = "A call longer than the model's context, tokens: "
        private const val LOG_TAG = "LlamaLlmEngine"
        private const val LOAD_FAILED_MESSAGE = "The chat model failed to load"
        private const val ENGINE_FAILED_MESSAGE = "The chat model failed"
    }
}
