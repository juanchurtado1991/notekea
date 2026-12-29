package app.notekea.editor.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.TitleAsFileName
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.AttachmentFolder
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.createUnderFreeName
import kotlin.time.Clock

/**
 * Attaches a file to `note` and gives the path to embed: a vault file is linked where it is; anything else is saved
 * into the attachments folder ([AttachmentFolder]), or a chart into [ChartFile.FOLDER], under the first free name,
 * numbered as Obsidian does.
 */
class AttachFileUseCase(
    private val attachmentStore: AttachmentStore,
    private val vaultSettingsReader: VaultSettingsReader,
    private val noteFileOperations: NoteFileOperations,
    private val localCalendar: LocalCalendar,
    private val clock: Clock
) {
    private val momentFormat = MomentFormat()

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

        val written = sourceName.substringBeforeLast(EXTENSION_MARK)
        val stem = linkable(written).ifEmpty { UNNAMED }

        val extension = linkable(sourceName.removePrefix(written))
            .takeIf { it.isNotEmpty() }
            ?.let { EXTENSION_MARK + it }
            .orEmpty()

        val isChart = (stem + extension).endsWith(ChartFile.EXTENSION, true)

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
            stem,
            extension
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
     * [name] without the characters some system or an embed cannot hold: brackets become parentheses (`]]` would end
     * the embed), any other a space.
     */
    private fun linkable(name: String): String =
        TitleAsFileName.of(name.replace(oldChar = '[', newChar = '(').replace(oldChar = ']', newChar = ')'), GAP)

    /** A pasted screenshot or image, named as Obsidian names it. */
    fun pastedImage(bytes: ByteArray): AttachmentSource {
        val time = momentFormat.format(localCalendar.momentOf(clock.now()), COMPACT_TIME)
        return AttachmentSource.Content(PASTED_IMAGE_PREFIX + time + PNG_EXTENSION, bytes)
    }

    companion object {
        private const val COMPACT_TIME = "YYYYMMDDHHmmss"
        private const val EXTENSION_MARK = "."
        private const val PASTED_IMAGE_PREFIX = "Pasted image "
        private const val PNG_EXTENSION = ".png"
        private const val GAP = " "
        private const val UNNAMED = "Untitled"
        private const val WINDOWS_SEPARATOR = "\\"
    }
}
