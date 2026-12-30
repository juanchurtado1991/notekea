package app.notekea.core.notes.domain.attachments

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.links.resolvedFrom

class AttachmentFolder(private val setting: String? = null) {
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
