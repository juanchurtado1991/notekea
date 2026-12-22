package app.notekea.core.notes.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.VaultSettingsWriter
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/**
 * Each field is set in place with [JsonFields], so the rest stays as Obsidian wrote it; a missing file or folder is
 * made.
 */
class ObsidianVaultSettingsWriter(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers
) : VaultSettingsWriter {
    override suspend fun setAttachmentFolder(
        vaultPath: String,
        folder: String
    ): Outcome<Unit, NotesError> = write(
        vaultPath,
        ObsidianSettingsFiles.APP,
        mapOf(ATTACHMENTS to folder)
    )

    override suspend fun setDailyNotes(
        vaultPath: String,
        folder: String,
        format: String
    ): Outcome<Unit, NotesError> = write(
        vaultPath,
        ObsidianSettingsFiles.DAILY_NOTES,
        mapOf(FOLDER to folder, FORMAT to format)
    )

    override suspend fun setTemplatesFolder(
        vaultPath: String,
        folder: String
    ): Outcome<Unit, NotesError> = write(
        vaultPath,
        ObsidianSettingsFiles.TEMPLATES,
        mapOf(FOLDER to folder)
    )

    private suspend fun write(
        vaultPath: String,
        fileName: String,
        fields: Map<String, String>
    ): Outcome<Unit, NotesError> = withContext(dispatchers.io) {
        val folder: Path = vaultPath.toPath() / ObsidianSettingsFiles.FOLDER
        val file = folder / fileName

        try {
            fileSystem.createDirectories(folder)

            val before = if (fileSystem.exists(file)) {
                fileSystem.read(file) { readUtf8() }
            } else {
                ""
            }

            val after = fields.entries.fold(before) { json, (name, value) ->
                JsonFields.withText(json, name, value)
            }

            // A crash half way never leaves Obsidian a cut file, and a move refused (Windows, while
            // Obsidian reads the file) leaves no `app.json.notekea-tmp` behind.
            fileSystem.writeWhole(file, after)

            Outcome.Success(Unit)
        } catch (_: IOException) {
            Outcome.Failure(NotesError.OperationFailed("${ObsidianSettingsFiles.FOLDER}/$fileName"))
        }
    }

    private companion object {
        const val ATTACHMENTS = "attachmentFolderPath"
        const val FOLDER = "folder"
        const val FORMAT = "format"
    }
}
