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
            attachmentStore
                .pathInVault(
                    vaultPath,
                    source.absolutePath
                )?.let {
                    return Outcome.Success(it)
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
                    .substringAfterLast(WINDOWS_SEPARATOR)
            }
        }

        val name = linkable(sourceName)

        val isChart = name.endsWith(ChartFile.EXTENSION, true)

        val folder = if (isChart) {
            ChartFile.FOLDER
        } else {
            val setting = vaultSettingsReader.attachmentFolderPath(vaultPath)
            AttachmentFolder(setting = setting).folderFor(note)
        }

        return createUnderFreeName(
            noteFileOperations,
            vaultPath,
            folder,
            name.substringBeforeLast(EXTENSION_MARK),
            name.removePrefix(
                name.substringBeforeLast(EXTENSION_MARK)
            )
        ) { path ->
            when (source) {
                is AttachmentSource.Content -> {
                    attachmentStore.write(vaultPath, path, source.bytes)
                }

                is AttachmentSource.File -> {
                    attachmentStore.copy(
                        vaultPath,
                        source.absolutePath,
                        path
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
        .replace(SPACES, " ")
        .trim()

    /** A screenshot or copied image as Obsidian names it when pasted. */
    fun pastedImage(bytes: ByteArray): AttachmentSource = AttachmentSource.Content(
        PASTED_IMAGE_PREFIX + localTimeFormatter.compact(clock.now()) + PNG_EXTENSION,
        bytes
    )

    companion object {
        private const val EXTENSION_MARK = "."
        private val LINK_BREAKERS = MarkdownPatterns.LINK_BREAKERS
        private const val PASTED_IMAGE_PREFIX = "Pasted image "
        private const val PNG_EXTENSION = ".png"
        private val SPACES = Regex(" {2,}")
        private const val WINDOWS_SEPARATOR = "\\"
    }
}
