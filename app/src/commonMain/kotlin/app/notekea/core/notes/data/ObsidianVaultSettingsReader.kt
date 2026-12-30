package app.notekea.core.notes.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.TemplateSettings
import co.touchlab.kermit.Logger
import com.ghost.serialization.Ghost
import com.ghost.serialization.exception.GhostJsonException
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toPath

/** A missing or unreadable file means no setting: Notekea falls back to its defaults. */
class ObsidianVaultSettingsReader(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers
) : VaultSettingsReader {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun attachmentFolderPath(vaultPath: String): String? = readJson(
        vaultPath,
        ObsidianSettingsFiles.APP
    ) { json -> Ghost.deserialize<ObsidianAppSettings>(json).attachmentFolderPath }

    override suspend fun dailyNotes(vaultPath: String): DailyNoteSettings? = readJson(
        vaultPath,
        ObsidianSettingsFiles.DAILY_NOTES
    ) { json ->
        val settings = Ghost.deserialize<ObsidianDailyNotes>(json)

        DailyNoteSettings(
            settings.folder
                ?.trim()
                .orEmpty()
                .trim(RelativePath.SEPARATOR.single()),
            settings.format
                ?.trim()
                .orEmpty()
                .ifEmpty { MomentFormat.ISO_DATE },
            settings
                .template
                ?.trim()
                ?.removeSuffix(RelativePath.MARKDOWN_EXTENSION)
                ?.ifEmpty { null }
        )
    }

    override suspend fun templates(vaultPath: String): TemplateSettings? = readJson(
        vaultPath,
        ObsidianSettingsFiles.TEMPLATES
    ) { json ->
        val settings = Ghost.deserialize<ObsidianTemplates>(json)

        TemplateSettings(
            settings.folder
                ?.trim()
                .orEmpty()
                .trim(RelativePath.SEPARATOR.single()),
            settings.dateFormat
                ?.trim()
                .orEmpty()
                .ifEmpty { MomentFormat.ISO_DATE },
            settings.timeFormat
                ?.trim()
                .orEmpty()
                .ifEmpty { MomentFormat.SHORT_TIME }
        )
    }

    override suspend fun dailyNotesOrDefault(vaultPath: String): DailyNoteSettings =
        dailyNotes(vaultPath) ?: DailyNoteSettings.DEFAULT

    // Obsidian keeps no more for it than for reading them.
    override suspend fun dailyNotesForNew(vaultPath: String): DailyNoteSettings = dailyNotesOrDefault(vaultPath)

    override suspend fun templatesOrDefault(vaultPath: String): TemplateSettings =
        templates(vaultPath) ?: TemplateSettings.DEFAULT

    /** Null when the file is missing or unreadable. */
    private suspend fun <T> readJson(
        vaultPath: String,
        fileName: String,
        decode: (String) -> T
    ): T? = withContext(dispatchers.io) {
        val file = vaultPath.toPath() / ObsidianSettingsFiles.FOLDER / fileName

        try {
            if (!fileSystem.exists(file)) return@withContext null
            decode(fileSystem.read(file) { readUtf8() })
        } catch (exception: IOException) {
            unreadable(fileName, exception)
        } catch (exception: GhostJsonException) {
            unreadable(fileName, exception)
        }
    }

    private fun <T> unreadable(fileName: String, cause: Exception): T? {
        logger.w(cause) {
            UNREADABLE_MESSAGE + fileName
        }

        return null
    }

    companion object {
        private const val LOG_TAG = "VaultSettingsReader"
        private const val UNREADABLE_MESSAGE = "A vault setting cannot be read, using the default instead: "
    }
}
