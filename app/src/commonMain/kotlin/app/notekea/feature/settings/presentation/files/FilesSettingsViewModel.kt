package app.notekea.feature.settings.presentation.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteScanner
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.core.notes.domain.settings.VaultSettingsWriter
import app.notekea.core.ui.mvi.BaseViewModel
import co.touchlab.kermit.Severity
import kotlin.time.Clock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class FilesSettingsViewModel(
    private val reader: VaultSettingsReader,
    private val writer: VaultSettingsWriter,
    private val noteScanner: NoteScanner,
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val vaultPath: String?
) : BaseViewModel<FilesSettingsState, FilesSettingsIntent, Nothing>(FilesSettingsState(vaultPath != null)) {

    // Loads and saves take turns, so a load never shows an old value over a choice.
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
                formats = DateFormatChoice.choicesOf(CalendarDate.today(localCalendar, clock), format)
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

                if (saved is Outcome.Failure) {
                    loadSettings(vault)
                    reduce { it.copy(hasFailed = true) }
                }
            }
        }
    }

    private suspend fun saveDaily(vault: String, chosen: FilesSettingsState): Outcome<Unit, NotesError> =
        writer.setDailyNotes(vault, chosen.dailyFolder, chosen.dailyFormat)

    private companion object {
        const val FAILED_MESSAGE = "Files settings failed"
    }
}
