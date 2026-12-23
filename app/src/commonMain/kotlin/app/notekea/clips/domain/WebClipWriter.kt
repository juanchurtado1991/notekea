package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.createFilled
import app.notekea.core.notes.domain.createUnderFreeName
import app.notekea.core.notes.domain.fillCreated

/**
 * Writes a clip to `Web sources/` under the first free name, numbered as every new note is ("Overview 1"); returns the
 * note to open, or null when the disk refused it.
 */
class WebClipWriter(
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore
) {
    /** The page alone, as one note. */
    suspend fun page(vaultPath: String, clip: WebClip, today: String): RelativePath? {
        noteFileOperations.createFolder(vaultPath, WebClipNote.FOLDER)

        val path = createdUnder(
            vaultPath,
            WebClipNote.nameOf(clip.title)
        ) ?: return null

        val text = WebSourceNote.marked(WebClipNote.textOf(clip, today))
        val written = fillCreated(noteFileOperations, noteContentStore, vaultPath, path, text)
        return path.takeIf { written is Outcome.Success }
    }

    /** The page as the index of its folder of pages, both under a name no note or folder has yet. */
    suspend fun section(
        vaultPath: String,
        done: SectionStep.Done,
        today: String,
        levels: Int
    ): RelativePath? {
        noteFileOperations.createFolder(vaultPath, WebClipNote.FOLDER)

        val index = createdUnder(
            vaultPath,
            WebClipNote.nameOf(done.main.title),
            true
        ) ?: return null

        val notes = WebClipSection.notesOf(
            done,
            today,
            levels,
            index.nameWithoutExtension,
            index.folder
        )

        val folder = index.folder.child(index.nameWithoutExtension.lowercase())
        noteFileOperations.createFolder(vaultPath, folder)

        val isWritten = notes.all { (path, clipped) ->
            val text = WebSourceNote.marked(clipped)

            val written = if (path == index) {
                fillCreated(noteFileOperations, noteContentStore, vaultPath, path, text)
            } else {
                createFilled(noteFileOperations, noteContentStore, vaultPath, path, text)
            }

            written is Outcome.Success
        }

        return index.takeIf { isWritten }
    }

    // A section's index takes a name its folder of pages does not have either, in lowercase as it is made.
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
