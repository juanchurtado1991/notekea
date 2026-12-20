package app.notekea.editor.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.createUnderFreeName
import kotlin.time.Clock

/**
 * Attaches a file to `note` and gives the path to embed: a file already in the vault is linked where it is; anything
 * else is saved into the note's attachments folder ([AttachmentFolder]), a chart into the charts' ([ChartFile.FOLDER]),
 * under the first free name, numbered as Obsidian does, and never holding what would end its embed (`[]#^|`).
 */
class AttachFileUseCase(
    private val attachmentStore: AttachmentStore,
    private val vaultSettingsReader: VaultSettingsReader,
    private val noteFileOperations: NoteFileOperations,
    private val localTimeFormatter: LocalTimeFormatter,
    private val clock: Clock
) {
    suspend operator fun invoke(
        vaultPath: String,
        note: RelativePath,
        source: AttachmentSource
    ): Outcome<RelativePath, NotesError> {
        if (source is AttachmentSource.File) {
            attachmentStore.pathInVault(
                vaultPath = vaultPath,
                absolutePath = source.absolutePath
            )?.let {
                return Outcome.Success(value = it)
            }
        }

        val sourceName = when (source) {
            is AttachmentSource.Content -> {
                source.name
            }

            is AttachmentSource.File -> {
                source
                    .absolutePath
                    .substringAfterLast(delimiter = RelativePath.SEPARATOR)
                    .substringAfterLast(delimiter = WINDOWS_SEPARATOR)
            }
        }

        val name = linkable(name = sourceName)

        val isChart = name.endsWith(suffix = ChartFile.EXTENSION, ignoreCase = true)

        val folder = if (isChart) {
            ChartFile.FOLDER
        } else {
            val setting = vaultSettingsReader.attachmentFolderPath(vaultPath = vaultPath)
            AttachmentFolder(setting = setting).folderFor(note = note)
        }

        return createUnderFreeName(
            noteFileOperations = noteFileOperations,
            vaultPath = vaultPath,
            folder = folder,
            baseName = name.substringBeforeLast(delimiter = EXTENSION_MARK),
            extension = name.removePrefix(
                prefix = name.substringBeforeLast(delimiter = EXTENSION_MARK)
            )
        ) { path ->
            when (source) {
                is AttachmentSource.Content -> {
                    attachmentStore.write(vaultPath = vaultPath, path = path, bytes = source.bytes)
                }

                is AttachmentSource.File -> {
                    attachmentStore.copy(
                        vaultPath = vaultPath,
                        absolutePath = source.absolutePath,
                        path = path
                    )
                }
            }
        }
    }

    /**
     * [name] as an embed can hold it: brackets become parentheses (`Game [v0].nsp` is `Game (v0).nsp`, where `]]`
     * ended the embed) and `#`, `^` and `|`, which start a heading, a block or a size, become spaces.
     */
    private fun linkable(name: String): String = name
        .replace(oldChar = '[', newChar = '(')
        .replace(oldChar = ']', newChar = ')')
        .replace(regex = LINK_BREAKERS, replacement = " ")
        .replace(regex = SPACES, replacement = " ")
        .trim()

    /** A screenshot or copied image as Obsidian names it when pasted. */
    fun pastedImage(bytes: ByteArray): AttachmentSource = AttachmentSource.Content(
        name =
        PASTED_IMAGE_PREFIX + localTimeFormatter.compact(instant = clock.now()) + PNG_EXTENSION,
        bytes = bytes
    )

    companion object {
        private const val EXTENSION_MARK = "."
        private val LINK_BREAKERS = MarkdownPatterns.LINK_BREAKERS
        private const val PASTED_IMAGE_PREFIX = "Pasted image "
        private const val PNG_EXTENSION = ".png"
        private val SPACES = Regex(pattern = " {2,}")
        private const val WINDOWS_SEPARATOR = "\\"
    }
}
