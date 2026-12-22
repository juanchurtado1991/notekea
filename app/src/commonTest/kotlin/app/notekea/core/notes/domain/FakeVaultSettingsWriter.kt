package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/**
 * [VaultSettingsWriter] in memory: what was written, by file, and a failure to give instead when [fails]. An attachment
 * folder written is what [reader] gives from then on, as on the disk.
 */
class FakeVaultSettingsWriter(
    private val reader: FakeVaultSettingsReader? = null,
    var fails: Boolean = false
) : VaultSettingsWriter {
    val written = mutableListOf<String>()

    override suspend fun setAttachmentFolder(
        vaultPath: String,
        folder: String
    ): Outcome<Unit, NotesError> = written("app.json attachmentFolderPath=$folder").also {
        if (!fails) reader?.attachmentFolder = folder
    }

    override suspend fun setDailyNotes(
        vaultPath: String,
        folder: String,
        format: String
    ): Outcome<Unit, NotesError> = written("daily-notes.json folder=$folder format=$format")

    override suspend fun setTemplatesFolder(
        vaultPath: String,
        folder: String
    ): Outcome<Unit, NotesError> = written("templates.json folder=$folder")

    private fun written(text: String): Outcome<Unit, NotesError> {
        if (fails) return Outcome.Failure(NotesError.OperationFailed(".obsidian"))
        written += text
        return Outcome.Success(Unit)
    }
}
