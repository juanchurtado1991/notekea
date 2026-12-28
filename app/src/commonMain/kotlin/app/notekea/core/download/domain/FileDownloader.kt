package app.notekea.core.download.domain

import kotlinx.coroutines.flow.Flow

/** Downloads a [DownloadFile] into its folder, resuming from the bytes already there. */
interface FileDownloader {
    /**
     * Emits the bytes of [file] on the disk as they arrive, then the outcome. Cancelling the collection pauses it:
     * the bytes stay for the next call.
     */
    fun download(file: DownloadFile, fromByte: Long): Flow<DownloadStep>
}
