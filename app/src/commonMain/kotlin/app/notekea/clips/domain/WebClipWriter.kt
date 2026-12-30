package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.createFilled
import app.notekea.core.notes.domain.createUnderFreeName
import app.notekea.core.notes.domain.fillCreated

class WebClipWriter(
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore
) {
    suspend fun page(vaultPath: String, clip: WebClip, today: String): RelativePath? {
        noteFileOperations.createFolder(vaultPath, WebClipNote.FOLDER)

        val path = createdUnder(vaultPath, WebClipNote.nameOf(clip.title)) ?: return null

        val text = WebClipNote.textOf(clip, today)
        val written = fillCreated(noteFileOperations, noteContentStore, vaultPath, path, text)
        return path.takeIf { written is Outcome.Success }
    }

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

        val isWritten = notes.all { (path, text) ->
            val written = if (path == index) {
                fillCreated(noteFileOperations, noteContentStore, vaultPath, path, text)
            } else {
                createFilled(noteFileOperations, noteContentStore, vaultPath, path, text)
            }

            written is Outcome.Success
        }

        return index.takeIf { isWritten }
    }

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
