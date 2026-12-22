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
 * [VaultSettingsWriter] on Obsidian's files in `.obsidian/`, each field set in place with [JsonFields] so the rest of
 * the file stays as Obsidian wrote it; a missing file or folder is made.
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
        APP_FILE,
        mapOf(ATTACHMENTS to folder)
    )

    override suspend fun setDailyNotes(
        vaultPath: String,
        folder: String,
        format: String
    ): Outcome<Unit, NotesError> = write(
        vaultPath,
        DAILY_NOTES_FILE,
        mapOf(FOLDER to folder, FORMAT to format)
    )

    override suspend fun setTemplatesFolder(
        vaultPath: String,
        folder: String
    ): Outcome<Unit, NotesError> = write(
        vaultPath,
        TEMPLATES_FILE,
        mapOf(FOLDER to folder)
    )

    private suspend fun write(
        vaultPath: String,
        fileName: String,
        fields: Map<String, String>
    ): Outcome<Unit, NotesError> = withContext(dispatchers.io) {
        val folder: Path = vaultPath.toPath() / SETTINGS_FOLDER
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
            Outcome.Failure(NotesError.OperationFailed("$SETTINGS_FOLDER/$fileName"))
        }
    }

    private companion object {
        const val SETTINGS_FOLDER = ".obsidian"
        const val APP_FILE = "app.json"
        const val DAILY_NOTES_FILE = "daily-notes.json"
        const val TEMPLATES_FILE = "templates.json"
        const val ATTACHMENTS = "attachmentFolderPath"
        const val FOLDER = "folder"
        const val FORMAT = "format"
    }
}
