package app.notekea.core.notes.data

import app.notekea.core.platform.data.writeWhole
import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.settings.VaultSettingsWriter
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

class ObsidianVaultSettingsWriter(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers
) : VaultSettingsWriter {
    override suspend fun setAttachmentFolder(vaultPath: String, folder: String): Outcome<Unit, NotesError> = write(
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

    override suspend fun setTemplatesFolder(vaultPath: String, folder: String): Outcome<Unit, NotesError> = write(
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

            val after = fields.entries.fold<_, String?>(before) { json, (name, value) ->
                json?.let { JsonFields.withText(it, name, value) }
            } ?: return@withContext Outcome.Failure(NotesError.Unreadable(nameOf(fileName)))

            // A crash never leaves Obsidian a cut file, and a refused move (Windows, file open) leaves no temp file.
            fileSystem.writeWhole(file, after)

            Outcome.Success(Unit)
        } catch (_: IOException) {
            Outcome.Failure(NotesError.OperationFailed(nameOf(fileName)))
        }
    }

    private fun nameOf(fileName: String): String = "${ObsidianSettingsFiles.FOLDER}/$fileName"

    private companion object {
        const val ATTACHMENTS = "attachmentFolderPath"
        const val FOLDER = "folder"
        const val FORMAT = "format"
    }
}
