package app.notekea.core.download.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * [FileDownloader] that writes into a [FakeDownloadStorage] in [chunks] steps: a file in [failing] stops halfway with
 * a network error, and a file in [held] waits after its first half, as a slow connection does, until it
 * is cancelled (paused). Every call is kept in [calls], with the byte it resumed from.
 */
class FakeFileDownloader(
    private val storage: FakeDownloadStorage,
    private val chunks: Int = 2
) : FileDownloader {
    val calls = mutableListOf<Pair<String, Long>>()
    val failing = mutableSetOf<String>()
    val held = mutableSetOf<String>()

    override fun download(file: DownloadFile, fromByte: Long): Flow<DownloadStep> = flow {
        calls += file.fileName to fromByte
        val step = (file.sizeBytes - fromByte) / chunks
        var onDisk = fromByte

        repeat(chunks) { index ->
            onDisk = if (index == chunks - 1) file.sizeBytes else onDisk + step
            storage.partial[file.fileName] = onDisk
            emit(DownloadStep.Received(onDisk))

            if (index == 0 && file.fileName in failing) {
                emit(
                    DownloadStep.Finished(
                        Outcome.Failure(DownloadError.Network)
                    )
                )

                return@flow
            }

            if (index == 0 && file.fileName in held) awaitCancellation()
        }

        emit(DownloadStep.Finished(Outcome.Success(Unit)))
    }
}
