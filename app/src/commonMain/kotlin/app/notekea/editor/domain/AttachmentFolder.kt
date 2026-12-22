package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.resolvedFrom

/**
 * Where new attachments of a note are saved, as Obsidian's `attachmentFolderPath` setting says:
 * `/` the vault root, `./` the note's own folder, `./images` a folder inside the note's folder, any other path a fixed
 * folder of the vault. Without the setting, Notekea uses `attachments/` at the vault root.
 */
class AttachmentFolder(private val setting: String?) {
    fun folderFor(note: RelativePath): RelativePath {
        val written = setting?.trim()
        val noteFolder = note.folder

        return when {
            written.isNullOrEmpty() -> {
                RelativePath(DEFAULT_FOLDER)
            }

            written == VAULT_ROOT -> {
                RelativePath.ROOT
            }

            written == NOTE_FOLDER || written == NOTE_FOLDER_SHORT -> {
                noteFolder
            }

            written.startsWith(NOTE_FOLDER) -> {
                resolvedFrom(noteFolder, written)
                    ?: noteFolder
            }

            else -> {
                resolvedFrom(RelativePath.ROOT, written) ?: RelativePath.ROOT
            }
        }
    }

    companion object {
        private const val DEFAULT_FOLDER = "attachments"
        private const val NOTE_FOLDER = "./"
        private const val NOTE_FOLDER_SHORT = "."
        private const val VAULT_ROOT = "/"
    }
}
