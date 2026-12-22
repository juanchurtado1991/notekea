package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.resolvedFrom

/**
 * Where a note's new attachments go, per Obsidian's `attachmentFolderPath`: `/` the vault root, `./` the note's folder,
 * `./images` a folder inside it, any other path a fixed vault folder. Without the setting, `attachments/` at the root.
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
