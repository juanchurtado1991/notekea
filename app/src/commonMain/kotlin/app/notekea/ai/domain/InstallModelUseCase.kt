package app.notekea.ai.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow

/**
 * Installs [ChatModel] and the catalog's reranker as one: checks the disk has room, downloads each missing file from
 * where it stopped and checks its SHA-256, stopping at the first failure. [counted] are the files the installation
 * counted when it began ([ModelFiles.missing] then), so a resumed one keeps its total.
 */
class InstallModelUseCase(
    private val storage: ModelStorage,
    private val downloader: ModelDownloader
) {
    operator fun invoke(
        model: ChatModel,
        reranker: ModelFile,
        counted: List<ModelFile>
    ): Flow<InstallProgress> = flow {
        val missing = ModelFiles.missing(storage, model, reranker)

        val partial = missing.associateWith { storage.partialBytes(it) }

        val totalBytes = counted.sumOf { it.sizeBytes }
        val neededBytes = missing.sumOf { it.sizeBytes } - partial.values.sum()
        val noRoom = noRoomFor(neededBytes + SPARE_BYTES)

        if (noRoom != null) {
            emit(InstallProgress.Failed(noRoom))
            return@flow
        }

        var doneBefore = (counted - missing.toSet()).sumOf { it.sizeBytes }

        for (file in missing) {
            val failure = install(
                file,
                partial.getValue(file),
                doneBefore,
                totalBytes
            )

            if (failure != null) {
                emit(InstallProgress.Failed(failure))
                return@flow
            }

            doneBefore += file.sizeBytes
        }

        emit(InstallProgress.Installed)
    }

    private suspend fun noRoomFor(bytes: Long): ModelError? = when (val free = storage.freeBytes()) {
        is Outcome.Failure -> free.error
        is Outcome.Success -> ModelError.NotEnoughDisk(bytes - free.value).takeIf { free.value < bytes }
    }

    /** Downloads and verifies one file, reporting its bytes after the [doneBefore] of the files before it. */
    private suspend fun FlowCollector<InstallProgress>.install(
        file: ModelFile,
        fromByte: Long,
        doneBefore: Long,
        totalBytes: Long
    ): ModelError? {
        emit(
            InstallProgress.Downloading(
                doneBefore + fromByte,
                totalBytes
            )
        )

        var failure: ModelError? = null

        if (fromByte < file.sizeBytes) {
            downloader.download(file = file, fromByte = fromByte).collect { step ->
                when (step) {
                    is DownloadStep.Received -> {
                        emit(
                            InstallProgress.Downloading(
                                doneBefore + step.bytesOnDisk,
                                totalBytes
                            )
                        )
                    }

                    is DownloadStep.Finished -> {
                        failure = step.outcome.errorOrNull()
                    }
                }
            }
        }

        if (failure != null) return failure
        emit(InstallProgress.Verifying)

        return storage.verifyAndInstall(file).errorOrNull()
    }

    private companion object {
        /** Room left on the disk after the download, so the models never fill it. */
        const val SPARE_BYTES = 500_000_000L
    }
}
