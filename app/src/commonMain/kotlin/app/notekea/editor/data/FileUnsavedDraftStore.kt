package app.notekea.editor.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.data.VaultKeyHash
import app.notekea.core.notes.data.writeWhole
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.UnsavedDraft
import app.notekea.editor.domain.UnsavedDraftStore
import co.touchlab.kermit.Logger
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path

/**
 * [UnsavedDraftStore] as plain files per note in [folder], so the draft can be read without Notekea too: the draft, the
 * text it was typed over and the note's path.
 */
class FileUnsavedDraftStore(
    private val fileSystem: FileSystem,
    private val folder: Path,
    private val dispatchers: AppDispatchers
) : UnsavedDraftStore {
    private val logger = Logger.withTag(LOG_TAG)

    // Both panes tell of the same rename: the second must find the draft moved, not half way.
    private val changes = Mutex()

    override suspend fun read(vaultPath: String, note: RelativePath): UnsavedDraft? = withContext(dispatchers.io) {
        val drafts = folderOf(vaultPath, note)
        textOf(drafts / DRAFT)?.let { UnsavedDraft(it, textOf(drafts / BASE)) }
    }

    override suspend fun write(
        vaultPath: String,
        note: RelativePath,
        draft: UnsavedDraft
    ): Boolean = changing {
        val drafts = folderOf(vaultPath, note)

        try {
            fileSystem.createDirectories(drafts)
            fileSystem.writeWhole(drafts / PATH, note.value)
            // An older base beside a new draft only asks before the draft replaces the note.
            fileSystem.writeWhole(drafts / DRAFT, draft.text)
            draft.basedOn?.let { fileSystem.writeWhole(drafts / BASE, it) }
            true
        } catch (exception: IOException) {
            logger.w(exception) { WRITE_FAILED_MESSAGE }
            false
        }
    }

    override suspend fun delete(vaultPath: String, note: RelativePath) = changing {
        try {
            fileSystem.deleteRecursively(folderOf(vaultPath, note))
        } catch (exception: IOException) {
            logger.w(exception) { DELETE_FAILED_MESSAGE }
        }
    }

    override suspend fun move(vaultPath: String, from: RelativePath, to: RelativePath) = changing {
        fileSystem.listOrNull(folder / VaultKeyHash.of(vaultPath)).orEmpty().forEach { drafts ->
            val note = textOf(drafts / PATH)?.let { RelativePath(it) } ?: return@forEach
            val moved = note.rebased(from, to)
            if (moved != note) moveTo(vaultPath, moved, drafts)
        }
    }

    private suspend fun <T> changing(change: suspend () -> T): T = withContext(dispatchers.io) {
        changes.withLock { change() }
    }

    private suspend fun moveTo(vaultPath: String, note: RelativePath, drafts: Path) {
        val place = folderOf(vaultPath, note)

        try {
            fileSystem.writeWhole(drafts / PATH, note.value)
            // What is there is of a note gone before this one took its name.
            fileSystem.deleteRecursively(place)
            fileSystem.atomicMove(drafts, place)
        } catch (exception: IOException) {
            logger.w(exception) { MOVE_FAILED_MESSAGE }
        }
    }

    private fun textOf(file: Path): String? = try {
        fileSystem.read(file) { readUtf8() }
    } catch (_: IOException) {
        null
    }

    private fun folderOf(vaultPath: String, note: RelativePath): Path =
        folder / VaultKeyHash.of(vaultPath) / VaultKeyHash.of(note.value)

    private companion object {
        const val BASE = "saved.md"
        const val DELETE_FAILED_MESSAGE = "An unsaved draft could not be deleted"
        const val DRAFT = "unsaved.md"
        const val LOG_TAG = "FileUnsavedDraftStore"
        const val MOVE_FAILED_MESSAGE = "An unsaved draft could not follow its note"
        const val PATH = "note.txt"
        const val WRITE_FAILED_MESSAGE = "An unsaved draft could not be written"
    }
}
