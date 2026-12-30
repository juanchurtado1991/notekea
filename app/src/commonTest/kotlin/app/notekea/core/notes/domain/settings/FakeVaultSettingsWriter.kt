package app.notekea.core.notes.domain.settings

import app.notekea.core.common.Outcome
import app.notekea.core.notes.domain.NotesError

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
