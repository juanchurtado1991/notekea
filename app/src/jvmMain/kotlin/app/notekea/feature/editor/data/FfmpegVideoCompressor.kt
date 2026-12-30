package app.notekea.feature.editor.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.feature.editor.domain.attachments.CompressError
import app.notekea.feature.editor.domain.attachments.CompressStep
import app.notekea.feature.editor.domain.attachments.VideoCompressor
import co.touchlab.kermit.Logger
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class FfmpegVideoCompressor internal constructor(
    private val installer: FfmpegInstaller,
    private val workFolder: Path,
    private val dispatchers: AppDispatchers
) : VideoCompressor {
    private val logger = Logger.withTag(LOG_TAG)

    private val emptiedFolder by lazy { workFolder.also { it.toFile().deleteRecursively() } }

    override suspend fun isOverLimit(source: String, maxBytes: Long): Boolean = withContext(dispatchers.io) {
        try {
            Files.size(Path.of(source)) > maxBytes
        } catch (_: IOException) {
            false
        }
    }

    override suspend fun discard(path: String) = withContext(dispatchers.io) {
        val file = Path.of(path)

        try {
            Files.deleteIfExists(file)
            file.parent?.let { Files.deleteIfExists(it) }
        } catch (_: IOException) {
            logger.w { "A compressed copy could not be deleted" }
        }

        Unit
    }

    override suspend fun toolDownloadBytes(): Long? = withContext(dispatchers.io) { installer.missingBytes() }

    override fun compress(source: String, maxBytes: Long): Flow<CompressStep> = channelFlow {
        val program = when (val installed = installer.program { send(CompressStep.Downloading(it)) }) {
            is Outcome.Failure -> return@channelFlow send(CompressStep.Failed(installed.error))
            is Outcome.Success -> installed.value
        }

        val seconds = durationOf(program, source)
            ?: return@channelFlow send(CompressStep.Failed(CompressError.Failed))

        val name = File(source).nameWithoutExtension
        val target = emptiedFolder.resolve(UUID.randomUUID().toString()).resolve("$name$MP4")
        Files.createDirectories(target.parent)

        var isHandedOver = false

        try {
            isHandedOver = encodeSmallEnough(
                program,
                source,
                target,
                seconds,
                maxBytes
            )
        } finally {
            // Also when cancelled, which a plain suspending call would skip.
            if (!isHandedOver) {
                withContext(NonCancellable) { discard(target.toString()) }
            }
        }
    }.catch { error ->
        if (error !is IOException) throw error
        logger.w(error) { FAILED_MESSAGE }
        emit(CompressStep.Failed(CompressError.Failed))
    }.flowOn(dispatchers.io)

    private suspend fun ProducerScope<CompressStep>.encodeSmallEnough(
        program: String,
        source: String,
        target: Path,
        seconds: Double,
        maxBytes: Long
    ): Boolean {
        var bitrate = VideoBitrate.of(seconds, maxBytes)

        repeat(ATTEMPTS) {
            val isMade = encode(
                program,
                source,
                target,
                bitrate,
                seconds
            )

            if (!isMade) return failed(FAILED_MESSAGE)

            if (Files.size(target) <= maxBytes) {
                send(CompressStep.Done(target.toString()))
                return true
            }

            bitrate = bitrate.copy(bitrate.videoKbps * LOWER_PERCENT / PERCENT)
        }

        return failed(TOO_BIG_MESSAGE)
    }

    private suspend fun ProducerScope<CompressStep>.failed(message: String): Boolean {
        logger.w { message }
        send(CompressStep.Failed(CompressError.Failed))
        return false
    }

    // FFmpeg prints the length ("Duration: 00:02:00.00") before failing for lack of an output.
    private suspend fun durationOf(program: String, source: String): Double? {
        val output = run(listOf(program, "-hide_banner", "-i", source)) { }.output
        val match = DURATION.find(output) ?: return null
        val (hours, minutes, seconds) = match.destructured
        val whole = hours.toDouble() * SECONDS_IN_HOUR + minutes.toDouble() * SECONDS_IN_MINUTE
        return whole + seconds.toDouble()
    }

    private suspend fun ProducerScope<CompressStep>.encode(
        program: String,
        source: String,
        target: Path,
        bitrate: VideoBitrate,
        seconds: Double
    ): Boolean {
        val video = bitrate.videoKbps

        val scale = bitrate.maxHeight?.let { listOf("-vf", "scale=-2:'min($it,ih)'") }.orEmpty()

        val arguments = listOf(program, "-hide_banner", "-nostats", "-y", "-i", source, "-threads", THREADS) +
            listOf("-c:v", "libopenh264", "-pix_fmt", "yuv420p", "-b:v", "${video}k") +
            listOf("-maxrate", "${video * MAX_RATE_PERCENT / PERCENT}k", "-bufsize", "${video * 2}k") + scale +
            listOf("-c:a", "aac", "-b:a", "${bitrate.audioKbps}k", "-movflags", "+faststart") +
            listOf("-progress", "pipe:1", target.toString())

        val finished = run(arguments) { line ->
            PROGRESS.matchEntire(line)?.let {
                val done = it.groupValues[1].toDouble() / MICROS / seconds
                trySend(CompressStep.Compressing(done.toFloat().coerceIn(0f, 1f)))
            }
        }

        // Stopped halfway, FFmpeg leaves a copy that is only the start.
        return finished.exitCode == SUCCESS && Files.isRegularFile(target) && Files.size(target) > 0
    }

    private suspend fun run(arguments: List<String>, onLine: (String) -> Unit): Finished {
        val process = ProcessBuilder(arguments).redirectErrorStream(true).start()
        val job = currentCoroutineContext()[Job]
        val stop = job?.invokeOnCompletion { process.destroyForcibly() }
        val output = StringBuilder()

        try {
            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    currentCoroutineContext().ensureActive()
                    output.appendLine(line)
                    onLine(line)
                }
            }

            process.waitFor()
        } finally {
            // Cancelled between two lines, FFmpeg is still running and would keep writing.
            if (process.isAlive) process.destroyForcibly()
            stop?.dispose()
        }

        return Finished(output.toString(), process.exitValue())
    }

    private class Finished(val output: String, val exitCode: Int)

    private companion object {
        const val LOG_TAG = "FfmpegVideoCompressor"
        const val FAILED_MESSAGE = "A video could not be compressed"
        const val TOO_BIG_MESSAGE = "A video could not be made small enough"
        const val MP4 = ".mp4"
        const val SUCCESS = 0
        const val THREADS = "4"
        const val ATTEMPTS = 3
        const val PERCENT = 100
        const val LOWER_PERCENT = 85
        const val MAX_RATE_PERCENT = 110
        const val MICROS = 1_000_000.0
        const val SECONDS_IN_HOUR = 3600
        const val SECONDS_IN_MINUTE = 60
        val DURATION = Regex("Duration: (\\d+):(\\d+):(\\d+(?:\\.\\d+)?)")
        val PROGRESS = Regex("out_time_us=(\\d+)")
    }
}
