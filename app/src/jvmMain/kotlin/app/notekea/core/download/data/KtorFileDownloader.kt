package app.notekea.core.download.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.download.domain.DownloadStep
import app.notekea.core.download.domain.FileDownloader
import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardOpenOption

/**
 * [FileDownloader] on Ktor: asks for the bytes after those already in the partial file (`Range`) and appends them;
 * a server that ignores the range sends the whole file, which then starts over.
 */
class KtorFileDownloader(
    private val client: HttpClient,
    private val folder: DownloadFolder,
    private val dispatchers: AppDispatchers
) : FileDownloader {
    private val logger = Logger.withTag(LOG_TAG)

    override fun download(file: DownloadFile, fromByte: Long): Flow<DownloadStep> = flow {
        val outcome = try {
            client
                .prepareGet(urlString = file.url) {
                    if (fromByte > 0) {
                        header(HttpHeaders.Range, "bytes=$fromByte-")
                    }
                }.execute { response -> save(response, file, fromByte) }
        } catch (exception: DiskWriteFailure) {
            logger.w(exception.cause) {
                "Download of ${file.fileName} could not be written"
            }

            Outcome.Failure(DownloadError.Storage)
        } catch (exception: IOException) {
            logger.w(exception) { "Download of ${file.fileName} stopped" }
            Outcome.Failure(DownloadError.Network)
        }

        emit(DownloadStep.Finished(outcome))
    }.flowOn(dispatchers.io)

    /**
     * Writes the body of [response] after the [fromByte] already there, or from the start when it is the whole file.
     */
    private suspend fun FlowCollector<DownloadStep>.save(
        response: HttpResponse,
        file: DownloadFile,
        fromByte: Long
    ): Outcome<Unit, DownloadError> {
        val resumes = response.status == HttpStatusCode.PartialContent

        val isRefused = !resumes && response.status != HttpStatusCode.OK

        if (isRefused) {
            logger.w { "Download of ${file.fileName} answered ${response.status.value}" }
            return Outcome.Failure(DownloadError.Network)
        }

        val options = if (resumes) APPEND_OPTIONS else REPLACE_OPTIONS
        var onDisk = if (resumes) fromByte else 0L
        var reported = onDisk
        val reportEvery = minOf(REPORT_EVERY_BYTES, file.sizeBytes / PERCENT)
        val channel = response.bodyAsChannel()
        val buffer = ByteArray(BUFFER_BYTES)

        writing({ Files.createDirectories(folder.root) })

        writing(block = {
            Files.newOutputStream(folder.partial(file), *options)
        }).use { output ->
            while (true) {
                val read = channel.readAvailable(buffer, 0, buffer.size)
                if (read < 0) break

                writing({ output.write(buffer, 0, read) })

                onDisk += read
                // More than the file has: it is another, and the disk is not filled with it.
                if (onDisk > Long.MAX_VALUE - 1) break

                if (onDisk - reported >= reportEvery) {
                    reported = onDisk
                    emit(DownloadStep.Received(onDisk))
                }
            }
        }

        emit(DownloadStep.Received(onDisk))
        if (onDisk == file.sizeBytes) return Outcome.Success(Unit)
        logger.w { "Download of ${file.fileName} ended at $onDisk of ${file.sizeBytes} bytes" }

        return Outcome.Failure(DownloadError.Network)
    }

    /** Runs [block], a write to the disk, telling its failures apart from the network's. */
    private inline fun <T> writing(block: () -> T): T = try {
        block()
    } catch (exception: IOException) {
        throw DiskWriteFailure(exception)
    }

    /** A write to the folder failed (a full disk, a folder gone), not the connection. */
    private class DiskWriteFailure(cause: IOException) : IOException(cause)

    companion object {
        /** The client files are downloaded with, which gives up on a server silent for [silenceMillis]. */
        fun client(silenceMillis: Long = SILENCE_MILLIS): HttpClient = HttpClient(OkHttp) {
            expectSuccess = false

            install(HttpTimeout) {
                connectTimeoutMillis = CONNECT_MILLIS
                socketTimeoutMillis = silenceMillis
            }
        }

        private val APPEND_OPTIONS = arrayOf(StandardOpenOption.CREATE, StandardOpenOption.APPEND)
        private val REPLACE_OPTIONS = arrayOf(
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE
        )
        private const val BUFFER_BYTES = 1 shl 16
        private const val LOG_TAG = "KtorFileDownloader"

        // A piece shown: 4 MB, or a hundredth of a smaller file.
        private const val REPORT_EVERY_BYTES = 4L shl 20
        private const val PERCENT = 100
        private const val CONNECT_MILLIS = 15_000L
        private const val SILENCE_MILLIS = 30_000L
    }
}
