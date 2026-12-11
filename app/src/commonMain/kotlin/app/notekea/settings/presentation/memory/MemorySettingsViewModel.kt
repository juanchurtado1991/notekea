package app.notekea.settings.presentation.memory

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.memory.domain.MemoryEdit
import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.presentation.BaseViewModel
import app.notekea.settings.domain.NoteTrash
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

/**
 * Settings → Chat memory (`docs/agent-memory.md`, "How the person sets it up") for the vault at [vaultPath]: the
 * memory read from `Notekea/Memory.md` and written back to it, so the note stays what is kept and this page only
 * shows it. A field is saved a moment after it is typed; Forget everything moves the note to the trash.
 */
class MemorySettingsViewModel(
    private val noteContentStore: NoteContentStore,
    private val noteFileOperations: NoteFileOperations,
    private val noteTrash: NoteTrash,
    private val attachmentStore: AttachmentStore,
    private val preferencesStore: AppPreferencesStore,
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val vaultPath: String?
) : BaseViewModel<MemorySettingsState, MemorySettingsIntent, Nothing>(
    initialState = MemorySettingsState(hasVault = vaultPath != null)
) {

    // Each field waits for its own pause, so typing in one never drops another's write (as Settings → Files does).
    private val saving = mutableMapOf<MemoryField, Job>()

    // The code review of 2026-12-11: a field's save and a Forget each read, change and write the whole note; taken
    // one at a time, neither writes over the other's change.
    private val writing = Mutex()

    init {
        launchGuarded(onError = ::logError) { load() }
    }

    override fun handleIntent(intent: MemorySettingsIntent) {
        when (intent) {
            MemorySettingsIntent.OnShown -> {
                launchGuarded(onError = ::logError) { load() }
            }

            MemorySettingsIntent.OnToggle -> {
                launchGuarded(onError = ::logError) {
                    val preferences = preferencesStore.observe().first()
                    val toggled = preferences.copy(chatMemory = !preferences.chatMemory)
                    preferencesStore.save(preferences = toggled)
                    reduce { it.copy(isOn = !preferences.chatMemory) }
                }
            }

            MemorySettingsIntent.OnPagesAskToggle -> {
                launchGuarded(onError = ::logError) {
                    val preferences = preferencesStore.observe().first()
                    val asks = !preferences.asksBeforePages
                    preferencesStore.save(preferences = preferences.copy(asksBeforePages = asks))
                    reduce { it.copy(asksBeforePages = asks) }
                }
            }

            is MemorySettingsIntent.OnFieldChange -> {
                changeField(field = intent.field, value = intent.value)
            }

            is MemorySettingsIntent.OnForget -> {
                edit { MemoryEdit.forgotten(note = it, line = intent.text) }
            }

            MemorySettingsIntent.OnForgetAll -> {
                reduce { it.copy(isForgetting = true) }
            }

            MemorySettingsIntent.OnForgetAllCancel -> {
                reduce { it.copy(isForgetting = false) }
            }

            MemorySettingsIntent.OnForgetAllConfirm -> {
                launchGuarded(onError = ::logError) { forgetAll() }
            }
        }
    }

    private suspend fun load() {
        val preferences = preferencesStore.observe().first()
        val isOn = preferences.chatMemory
        val asks = preferences.asksBeforePages

        val vault = vaultPath ?: return reduce { it.copy(isOn = isOn, asksBeforePages = asks) }

        val jobs = saving.toMap()
        val unsaved = jobs.filterValues { it.isActive }.keys
        val note = noteContentStore.read(vaultPath = vault, path = MemoryNote.PATH).orEmpty()

        val folders = attachmentStore.folders(vaultPath = vault)

        val read = MemoryField.entries.associateWith {
            MemoryEdit.fieldOf(note = note, section = it.section, prefix = it.prefix)
        }

        val learnt = MemoryNote.linesOf(text = note).filterNot { line ->
            MemoryField.entries.any {
                line.section == it.section && line.text.startsWith(prefix = it.prefix)
            }
        }

        // The code review of 2026-12-11 (as Settings → Files, 2026-11-22): a load over a field not saved yet put the
        // old value back. A field waiting to be saved, or typed in while the load ran, keeps what the person typed.
        reduce {
            val kept = unsaved + MemoryField.entries.filter { field ->
                saving[field] !== jobs[field]
            }

            it.copy(
                isOn = isOn,
                asksBeforePages = asks,
                fields = read.mapValues { (field, value) ->
                    if (field in kept) it.valueOf(field = field) else value
                },
                lines = learnt,
                folders = folders
                    .map { folder -> folder.value }
                    .filterNot { folder -> folder.startsWith(prefix = ".") }
                    .sorted()
            )
        }
    }

    private fun changeField(field: MemoryField, value: String) {
        reduce {
            it.copy(
                fields = it.fields + (field to value),
                hasFailed = false
            )
        }

        saving[field]?.cancel()

        saving[field] = launchGuarded(onError = ::logError) {
            delay(duration = PAUSE)

            write { note ->
                MemoryEdit.withField(
                    note = note,
                    section = field.section,
                    prefix = field.prefix,
                    value = value,
                    origin = originOf()
                )
            }
        }
    }

    private fun edit(change: (String) -> String) {
        launchGuarded(onError = ::logError) {
            write(change = change)
            load()
        }
    }

    // The memory's note read, changed and written whole; made when missing, with its folder.
    private suspend fun write(change: (String) -> String) {
        writing.withLock { writeUnlocked(change = change) }
    }

    private suspend fun writeUnlocked(change: (String) -> String) {
        val vault = vaultPath ?: return

        val before = noteContentStore.read(vaultPath = vault, path = MemoryNote.PATH)

        val after = change(before.orEmpty())
        if (after == before.orEmpty()) return

        if (before == null) {
            noteFileOperations.createFolder(vaultPath = vault, path = MemoryNote.FOLDER)
        }

        val written = noteContentStore.write(
            vaultPath = vault,
            path = MemoryNote.PATH,
            content = after
        )

        if (written is Outcome.Failure) reduce { it.copy(hasFailed = true) }
    }

    // The code review of 2026-12-11: a bare move to `.trash/Memory <date>.md` failed when the vault had no `.trash`
    // folder, or the day's name was taken; the trash makes the folder and picks a free name. A field still waiting
    // to be saved is dropped, so it does not write the note back.
    private suspend fun forgetAll() {
        val vault = vaultPath ?: return
        saving.values.forEach { it.cancel() }

        val isTrashed = writing.withLock {
            noteTrash.moveToTrash(vaultPath = vault, path = MemoryNote.PATH)
        }

        reduce {
            it.copy(
                isForgetting = false,
                hasFailed = !isTrashed
            )
        }

        load()
    }

    // When and how a field was written, kept as its line's hidden comment: "2026-11-15, settings".
    private fun originOf(): String =
        "${CalendarDate.today(
            localCalendar = localCalendar,
            clock = clock
        ).iso}, settings"

    private fun logError(throwable: Throwable) {
        logger.w(throwable = throwable) { FAILED_MESSAGE }
        reduce { it.copy(hasFailed = true) }
    }

    private companion object {
        const val FAILED_MESSAGE = "The chat's memory could not be read or written"
        val PAUSE = 600.milliseconds
    }
}
