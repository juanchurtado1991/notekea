package app.notekea.feature.clips.domain.clip

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createUnderFreeName
import app.notekea.core.notes.domain.text.createFilled
import app.notekea.core.notes.domain.text.fillCreated
import app.notekea.feature.clips.domain.section.SectionStep
import app.notekea.feature.clips.domain.section.WebClipSection
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class WebClipWriter(
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore
) {
    // Once begun it ends: a cancelled clip would leave an empty note, or pages no index lists.
    suspend fun page(vaultPath: String, clip: WebClip, today: String): RelativePath? = withContext(NonCancellable) {
        noteFileOperations.createFolder(vaultPath, WebClipNote.FOLDER)

        createdUnder(vaultPath, WebClipNote.nameOf(clip.title))
            ?.takeIf { fill(vaultPath, it, WebClipNote.textOf(clip, today)) }
    }

    /** The index, or null when a note was refused; the index then lists the pages before it, and an update the rest. */
    suspend fun section(
        vaultPath: String,
        done: SectionStep.Done,
        today: String,
        levels: Int
    ): RelativePath? = withContext(NonCancellable) {
        noteFileOperations.createFolder(vaultPath, WebClipNote.FOLDER)

        val index = createdUnder(
            vaultPath,
            WebClipNote.nameOf(done.main.title),
            true
        ) ?: return@withContext null

        noteFileOperations.createFolder(vaultPath, WebClipSection.folderOf(index))
        val pages = WebClipSection.pagesOf(done, index, today)

        val written = pages.takeWhile { page ->
            createFilled(noteFileOperations, noteContentStore, vaultPath, page.path, page.text) is Outcome.Success
        }

        val isIndexed = fill(vaultPath, index, WebClipSection.indexOf(done, written, today, levels))
        index.takeIf { isIndexed && written.size == pages.size }
    }

    private suspend fun fill(vaultPath: String, path: RelativePath, text: String): Boolean =
        fillCreated(noteFileOperations, noteContentStore, vaultPath, path, text) is Outcome.Success

    private suspend fun createdUnder(
        vaultPath: String,
        name: String,
        isFolderFree: Boolean = false
    ): RelativePath? {
        val created = createUnderFreeName(
            noteFileOperations,
            vaultPath,
            WebClipNote.FOLDER,
            name,
            RelativePath.MARKDOWN_EXTENSION
        ) { path ->
            val folder = path.folder.child(path.nameWithoutExtension.lowercase())

            val isFolderTaken = isFolderFree && noteFileOperations.exists(vaultPath, folder)

            if (isFolderTaken) {
                Outcome.Failure(NotesError.NameTaken(folder.name))
            } else {
                noteFileOperations.createFile(vaultPath, path)
            }
        }

        return (created as? Outcome.Success)?.value
    }
}
