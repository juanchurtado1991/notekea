package app.notekea.settings.presentation.files

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.VaultSettingsWriter
import app.notekea.core.presentation.BaseViewModel
import co.touchlab.kermit.Severity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/**
 * Settings → Files for the vault at [vaultPath], read from and written to its `.obsidian/` files so Obsidian and
 * Notekea agree; a choice is saved as it is made.
 */
class FilesSettingsViewModel(
    private val reader: VaultSettingsReader,
    private val writer: VaultSettingsWriter,
    private val noteScanner: NoteScanner,
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val vaultPath: String?
) : BaseViewModel<FilesSettingsState, FilesSettingsIntent, Nothing>(
        FilesSettingsState(vaultPath != null)
    ) {

    // Loads and saves take turns: a load never shows an old value over a choice, and the daily note's folder and
    // format, written together, never miss one another.
    private val filesLock = Mutex()

    init {
        load()
    }

    override fun handleIntent(intent: FilesSettingsIntent) {
        when (intent) {
            FilesSettingsIntent.OnShown -> {
                load()
            }

            is FilesSettingsIntent.OnAttachmentsChange -> {
                change({ it.copy(attachments = intent.folder) }) { vault, chosen ->
                    writer.setAttachmentFolder(vault, chosen.attachments)
                }
            }

            is FilesSettingsIntent.OnDailyFolderChange -> {
                change({ it.copy(dailyFolder = intent.folder) }, ::saveDaily)
            }

            is FilesSettingsIntent.OnDailyFormatChange -> {
                change({ it.copy(dailyFormat = intent.format) }, ::saveDaily)
            }

            is FilesSettingsIntent.OnTemplatesFolderChange -> {
                change({ it.copy(templatesFolder = intent.folder) }) { vault, chosen ->
                    writer.setTemplatesFolder(vault, chosen.templatesFolder)
                }
            }
        }
    }

    private fun load() {
        val vault = vaultPath ?: return

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            filesLock.withLock { loadSettings(vault) }

            // Every folder, the empty ones too: a new folder made for the attachments can be chosen.
            val listing = noteScanner.scan(vault).valueOrNull() ?: return@launchLogged

            reduce { current ->
                current.copy(folders = listing.folders.map { it.value }.sorted())
            }
        }
    }

    private suspend fun loadSettings(vault: String) {
        val attachments = reader.attachmentFolderPath(vault).orEmpty()
        val daily = reader.dailyNotes(vault)
        val templates = reader.templates(vault)
        val format = daily?.format.orEmpty()

        reduce {
            it.copy(
                attachments = attachments,
                dailyFolder = daily?.folder.orEmpty(),
                dailyFormat = format,
                templatesFolder = templates?.folder.orEmpty(),
                formats = DateFormatChoice.choicesOf(
                    CalendarDate.today(localCalendar, clock),
                    format
                )
            )
        }
    }

    private fun change(
        transform: (FilesSettingsState) -> FilesSettingsState,
        save: suspend (vault: String, chosen: FilesSettingsState) -> Outcome<Unit, NotesError>
    ) {
        val vault = vaultPath ?: return

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            filesLock.withLock {
                reduce { transform(it).copy(hasFailed = false) }
                val saved = save(vault, state.value)
                if (saved is Outcome.Failure) reduce { it.copy(hasFailed = true) }
            }
        }
    }

    private suspend fun saveDaily(vault: String, chosen: FilesSettingsState): Outcome<Unit, NotesError> =
        writer.setDailyNotes(vault, chosen.dailyFolder, chosen.dailyFormat)

    private companion object {
        const val FAILED_MESSAGE = "Files settings failed"
    }
}
