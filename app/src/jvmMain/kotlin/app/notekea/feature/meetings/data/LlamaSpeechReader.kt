package app.notekea.feature.meetings.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.download.data.DownloadFolder
import app.notekea.core.llm.data.LlamaParameters
import app.notekea.core.llm.domain.ModelTurn
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.SpeechReader
import co.touchlab.kermit.Logger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import net.ladenthin.llama.LlamaModel
import net.ladenthin.llama.parameters.InferenceParameters
import net.ladenthin.llama.parameters.ModelParameters
import net.ladenthin.llama.value.ChatMessage
import net.ladenthin.llama.value.ContentPart

/** The speech model on the processor, where it is several times faster than speech: the GPU stays for the chat. */
class LlamaSpeechReader(
    private val folder: DownloadFolder,
    private val nativeFolder: String,
    private val dispatchers: AppDispatchers,
    private val turn: ModelTurn
) : SpeechReader,
    AutoCloseable {
    private val logger = Logger.withTag(LOG_TAG)
    private val mutex = Mutex()

    @Volatile
    private var isClosing = false

    override suspend fun read(
        count: Int,
        soundAt: suspend (Int) -> Outcome<ByteArray, MeetingError>,
        onWait: suspend () -> Unit,
        onText: suspend (Int, String) -> Unit
    ): Outcome<Unit, MeetingError> = withContext(dispatchers.io) {
        mutex.withLock {
            if (SpeechModel.files.any { !folder.installed(it).toFile().isFile }) {
                return@withContext Outcome.Failure(MeetingError.NoModel)
            }

            try {
                LlamaParameters.extractTo(nativeFolder)
                readAll(count, soundAt, onWait, onText)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: RuntimeException) {
                failed(exception)
            } catch (error: LinkageError) {
                failed(error)
            }
        }
    }

    override fun close() {
        freed(CLOSE_WAIT)
    }

    /** False when it was still reading, with the model in memory. */
    fun freed(within: Duration): Boolean {
        isClosing = true
        return runBlocking { withTimeoutOrNull(within) { mutex.withLock { true } } } ?: false
    }

    /** Lets its model go for the chat's when that one is asked for, and goes on once the chat is quiet. */
    private suspend fun readAll(
        count: Int,
        soundAt: suspend (Int) -> Outcome<ByteArray, MeetingError>,
        onWait: suspend () -> Unit,
        onText: suspend (Int, String) -> Unit
    ): Outcome<Unit, MeetingError> {
        var next = 0

        while (next < count) {
            if (!turn.tryTake()) {
                onWait()
                turn.take()
            }

            try {
                LlamaModel(parameters()).use { model ->
                    do {
                        currentCoroutineContext().ensureActive()
                        if (isClosing) return Outcome.Failure(MeetingError.ModelFailed)

                        when (val sound = soundAt(next)) {
                            is Outcome.Failure -> return sound
                            is Outcome.Success -> onText(next, model.chatCompleteText(questionOf(sound.value)))
                        }

                        next++
                    } while (next < count && !turn.isWanted)
                }
            } finally {
                turn.giveBack()
            }
        }

        return Outcome.Success(Unit)
    }

    /**
     * The same sound is never read twice, and the engine would keep each one in case it were: gigabytes in a long
     * meeting.
     */
    internal fun parameters(): ModelParameters = LlamaParameters
        .of(folder.installed(SpeechModel.words).toString(), false)
        .setMmproj(folder.installed(SpeechModel.sound).toString())
        .setMmprojOffload(false)
        .setGpuLayers(0)
        .setParallel(1)
        .setCtxSize(CONTEXT_TOKENS)
        .setCacheRamMib(0)

    private fun questionOf(sound: ByteArray): InferenceParameters = InferenceParameters("")
        .withMessages(listOf(ChatMessage(USER, listOf(ContentPart.inputAudio(sound, WAV)))))
        .withNPredict(MAX_TOKENS)
        .withTemperature(0f)

    private fun failed(cause: Throwable): Outcome<Unit, MeetingError> {
        logger.e(cause) { FAILED }
        return Outcome.Failure(MeetingError.ModelFailed)
    }

    private companion object {
        const val LOG_TAG = "LlamaSpeechReader"
        const val FAILED = "The speech model failed"
        const val USER = "user"
        const val WAV = "wav"

        // Thirty seconds of sound are under 400 tokens, and of the fastest speech, in any language, under 1,000.
        const val CONTEXT_TOKENS = 4_096
        const val MAX_TOKENS = 1_024
        val CLOSE_WAIT = 2.seconds
    }
}
