package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.createUnderFreeName

/**
 * A clip written to `Web sources/` under the first name free, numbered as every new note is ("Overview",
 * "Overview 1"…): the note it opens on, or null when the disk refused one, said in the clip's dialog.
 */
class WebClipWriter(
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore
) {
    /** The page alone, as one note. */
    suspend fun page(vaultPath: String, clip: WebClip, today: String): RelativePath? {
        noteFileOperations.createFolder(vaultPath = vaultPath, path = WebClipNote.FOLDER)

        val path = createdUnder(
            vaultPath = vaultPath,
            name = WebClipNote.nameOf(title = clip.title)
        ) ?: return null

        val text = WebClipNote.textOf(clip = clip, today = today)
        return path.takeIf { isFilled(vaultPath = vaultPath, path = path, text = text) }
    }

    /** The page as the index of its folder of pages, both under a name no note or folder has yet. */
    suspend fun section(
        vaultPath: String,
        done: SectionStep.Done,
        today: String,
        levels: Int
    ): RelativePath? {
        noteFileOperations.createFolder(vaultPath = vaultPath, path = WebClipNote.FOLDER)

        val index = createdUnder(
            vaultPath = vaultPath,
            name = WebClipSection.nameOf(done = done),
            isFolderFree = true
        ) ?: return null

        val notes = WebClipSection.notesOf(
            done = done,
            today = today,
            levels = levels,
            name = index.nameWithoutExtension
        )

        val folder = WebClipNote.FOLDER.child(name = index.nameWithoutExtension.lowercase())
        noteFileOperations.createFolder(vaultPath = vaultPath, path = folder)

        val isWritten = notes.all { (path, text) ->
            val isCreated = path == index || isCreated(vaultPath = vaultPath, path = path)
            isCreated && isFilled(vaultPath = vaultPath, path = path, text = text)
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
            noteFileOperations = noteFileOperations,
            vaultPath = vaultPath,
            folder = WebClipNote.FOLDER,
            baseName = name,
            extension = RelativePath.MARKDOWN_EXTENSION
        ) { path ->
            val folder = WebClipNote.FOLDER.child(name = path.nameWithoutExtension.lowercase())

            val isFolderTaken =
                isFolderFree && noteFileOperations.exists(vaultPath = vaultPath, path = folder)

            if (isFolderTaken) {
                Outcome.Failure(error = NotesError.NameTaken(name = folder.name))
            } else {
                noteFileOperations.createFile(vaultPath = vaultPath, path = path)
            }
        }

        return (created as? Outcome.Success)?.value
    }

    private suspend fun isCreated(vaultPath: String, path: RelativePath): Boolean =
        noteFileOperations.createFile(vaultPath = vaultPath, path = path) is Outcome.Success

    // The code review of 2026-11-22: a note the disk refused was taken as written, and the dialog closed on nothing.
    private suspend fun isFilled(vaultPath: String, path: RelativePath, text: String): Boolean {
        val saved = noteContentStore.write(vaultPath = vaultPath, path = path, content = text)
        if (saved is Outcome.Success) return true
        noteFileOperations.deleteEmptyFile(vaultPath = vaultPath, path = path)
        return false
    }
}
