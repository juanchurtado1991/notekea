package app.notekea.feature.ai.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.llm.data.LlamaParameters
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.llm.domain.ModelTurn
import app.notekea.core.llm.domain.ReplyEnd
import app.notekea.feature.ai.domain.ModelSetup
import app.notekea.feature.ai.domain.ModelSetupSource
import co.touchlab.kermit.Logger
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import net.ladenthin.llama.LlamaModel
import net.ladenthin.llama.value.StopReason

class LlamaLlmEngine(
    private val setupSource: ModelSetupSource,
    private val nativeFolder: String,
    private val dispatchers: AppDispatchers,
    private val idleMillis: Long = IDLE_MILLIS,
    private val turn: ModelTurn = ModelTurn()
) : LlmEngine,
    AutoCloseable {
    private val logger = Logger.withTag(LOG_TAG)
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val loaded = MutableStateFlow<LoadedLlama?>(null)
    private var users = 0
    private var release: Job? = null

    @Volatile
    private var isClosing = false

    val isLoaded: Boolean get() = loaded.value != null

    override fun generate(messages: List<ChatMessage>, options: GenerationOptions): Flow<String> = channelFlow {
        withModels { models ->
            val tokens = withContext(dispatchers.io) {
                tokensOf(models, messages, options)
            }

            withRoom(models, tokens) {
                generated(models, messages, options)
            }
        }
    }

    private suspend fun ProducerScope<String>.generated(
        models: LoadedLlama,
        messages: List<ChatMessage>,
        options: GenerationOptions
    ) {
        withContext(dispatchers.io) {
            val reply = models.chat.generateChat(ChatParameters.inferenceOf(messages, options))

            val pieces = reply.iterator()
            val fence = options.jsonSchema?.let { JsonFence() }

            try {
                while (pieces.hasNext()) {
                    coroutineContext.ensureActive()
                    val piece = pieces.next()
                    val text = fence?.taken(piece.text) ?: piece.text
                    if (piece.stopReason == StopReason.MAX_TOKENS) coroutineContext[ReplyEnd]?.cut()
                    if (text.isNotEmpty()) send(text)
                }

                fence
                    ?.ended()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { send(it) }
            } finally {
                pieces.cancel()
                reply.close()
            }
        }
    }

    override suspend fun readiness(): Outcome<LlmModelInfo, LlmError> = when (val found = setupSource.current()) {
        is Outcome.Success -> {
            Outcome.Success(LlmModelInfo(found.value.size, found.value.contextTokens * found.value.slots))
        }

        is Outcome.Failure -> {
            found
        }
    }

    override suspend fun countTokens(text: String): Int = try {
        withModels { models ->
            withContext(dispatchers.io) { models.chat.encode(text).size }
        }
    } catch (_: LlmException) {
        (text.length + CHARS_PER_TOKEN - 1) / CHARS_PER_TOKEN
    }

    private fun tokensOf(
        models: LoadedLlama,
        messages: List<ChatMessage>,
        options: GenerationOptions
    ): Int = messages.sumOf {
        models.chat.encode(it.text).size + MESSAGE_TOKENS
    } + options.maxTokens

    override suspend fun rerank(query: String, texts: List<String>): Outcome<List<Float>, LlmError> = try {
        withModels { models ->
            withRoom(models, 0) {
                withContext(dispatchers.io) {
                    reranked(models, query, texts)
                }
            }
        }
    } catch (exception: LlmException) {
        Outcome.Failure(exception.error)
    }

    private fun reranked(
        models: LoadedLlama,
        query: String,
        texts: List<String>
    ): Outcome<List<Float>, LlmError> {
        val fitted = texts.map { text ->
            RerankText
                .fitted(query, text, ChatParameters.RERANKER_CONTEXT) {
                    models.reranker.encode(it).size
                }
        }

        val json = models.reranker.handleRerank(query, *fitted.toTypedArray())
        return Outcome.Success(RerankScores.parse(json, texts.size))
    }

    override fun close() {
        freed(CLOSE_WAIT)
    }

    /**
     * False when a reply still uses the model: the process must then not run the native exit, which aborts with Metal.
     */
    fun freed(within: Duration): Boolean {
        isClosing = true
        scope.cancel()

        return runBlocking {
            withTimeoutOrNull(within) {
                mutex.withLock { releaseWhenIdle() }
                loaded.first { it == null }
                true
            }
        } ?: false
    }

    private suspend fun <T> withModels(block: suspend (LoadedLlama) -> T): T {
        val models = mutex.withLock {
            if (isClosing) throw LlmException(LlmError.EngineFailed)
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
            logger.e(exception) { ENGINE_FAILED_MESSAGE }
            throw LlmException(LlmError.EngineFailed)
        } finally {
            // Not cancellable: a stopped reply waiting for the lock would never give its use back, keeping the model
            // loaded.
            withContext(NonCancellable) {
                mutex.withLock {
                    users--
                    releaseWhenIdle()
                }
            }
        }
    }

    private suspend fun <T> withRoom(models: LoadedLlama, tokens: Int, block: suspend () -> T): T {
        if (!models.room.fits(tokens)) {
            logger.e {
                TOO_LONG_MESSAGE + tokens
            }

            throw LlmException(LlmError.EngineFailed)
        }

        return models.room.withRoom(tokens, block)
    }

    private suspend fun current(): LoadedLlama {
        val setup = when (val found = setupSource.current()) {
            is Outcome.Success -> found.value
            is Outcome.Failure -> throw LlmException(found.error)
        }

        val models = loaded.value
        if (models != null && (models.setup == setup || users > 1)) return models
        unload()
        if (!setup.leavesRoomForSpeech) turn.take()

        // A Stop must not cut load-and-keep: the model would stay in memory with nobody to close it.
        return withContext(dispatchers.io + NonCancellable) {
            try {
                load(setup = setup).also { loaded.value = it }
            } finally {
                if (loaded.value == null && !setup.leavesRoomForSpeech) turn.giveBack()
            }
        }
    }

    private fun load(setup: ModelSetup): LoadedLlama {
        LlamaParameters.extractTo(nativeFolder)

        return try {
            val chat = LlamaModel(ChatParameters.chatOf(setup))

            val reranker = try {
                LlamaModel(ChatParameters.rerankerOf(setup))
            } catch (exception: RuntimeException) {
                chat.close()
                throw exception
            }

            LoadedLlama(setup, chat, reranker)
        } catch (exception: RuntimeException) {
            logger.e(exception) { LOAD_FAILED_MESSAGE }
            throw LlmException(LlmError.EngineFailed)
        } catch (error: LinkageError) {
            logger.e(error) { LOAD_FAILED_MESSAGE }
            throw LlmException(LlmError.EngineFailed)
        }
    }

    private fun releaseWhenIdle() {
        if (users > 0) return
        if (!scope.isActive) return unload()

        release = scope.launch {
            turn.awaitUnused(idleMillis)

            mutex.withLock {
                if (users == 0) unload()
            }
        }
    }

    private fun unload() {
        val models = loaded.value ?: return
        models.close()
        loaded.value = null
        if (!models.setup.leavesRoomForSpeech) turn.giveBack()
    }

    companion object {
        const val IDLE_MILLIS = 5 * 60_000L

        private val CLOSE_WAIT = 2.seconds

        private const val MESSAGE_TOKENS = 8
        private const val CHARS_PER_TOKEN = 4
        private const val TOO_LONG_MESSAGE = "A call longer than the model's context, tokens: "
        private const val LOG_TAG = "LlamaLlmEngine"
        private const val LOAD_FAILED_MESSAGE = "The chat model failed to load"
        private const val ENGINE_FAILED_MESSAGE = "The chat model failed"
    }
}
