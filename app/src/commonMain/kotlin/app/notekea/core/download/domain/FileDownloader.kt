package app.notekea.core.download.domain

import kotlinx.coroutines.flow.Flow

interface FileDownloader {
    /** Cancelling the collection pauses the download; the bytes stay for the next call. */
    fun download(file: DownloadFile, fromByte: Long): Flow<DownloadStep>
}
