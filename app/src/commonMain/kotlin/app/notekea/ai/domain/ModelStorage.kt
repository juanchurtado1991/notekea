package app.notekea.ai.domain

import app.notekea.core.domain.Outcome

/**
 * The models folder. A file is only under its own name once its SHA-256 matched, so [isInstalled] needs no new check;
 * until then its bytes are kept apart ([partialBytes]), so a paused download resumes where it stopped.
 */
interface ModelStorage {
    /** Where the models are kept, as shown to the person. */
    val folder: String

    suspend fun isInstalled(file: ModelFile): Boolean

    /** The bytes of [file] downloaded so far, 0 when none. */
    suspend fun partialBytes(file: ModelFile): Long

    /** The room left on the models folder's disk, or [ModelError.Storage] when the folder cannot be written. */
    suspend fun freeBytes(): Outcome<Long, ModelError>

    /** Checks the downloaded bytes against [ModelFile.sha256] and installs them, or deletes them when they differ. */
    suspend fun verifyAndInstall(file: ModelFile): Outcome<Unit, ModelError>

    /** Deletes [file], installed or partly downloaded; a failure when the disk keeps it, as one in use on Windows. */
    suspend fun delete(file: ModelFile): Outcome<Unit, ModelError>
}
