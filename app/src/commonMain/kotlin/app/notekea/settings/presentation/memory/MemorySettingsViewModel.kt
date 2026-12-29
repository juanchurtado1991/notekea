package app.notekea.settings.presentation.memory

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.memory.domain.MemoryEdit
import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.presentation.BaseViewModel
import app.notekea.settings.domain.NoteTrash
import kotlin.time.Clock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Settings → Chat memory for the vault at [vaultPath]: read from `Notekea/Memory.md` and written back to it, so the
 * note stays what is kept and this page only shows it. Forget everything moves the note to the trash.
 */
class MemorySettingsViewModel(
    private val noteContentStore: NoteContentStore,
    private val noteFileOperations: NoteFileOperations,
    private val noteTrash: NoteTrash,
    private val noteScanner: NoteScanner,
    private val preferencesStore: AppPreferencesStore,
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val vaultPath: String?
) : BaseViewModel<MemorySettingsState, MemorySettingsIntent, Nothing>(
        MemorySettingsState(vaultPath != null)
    ) {

    // Each change reads and writes the whole note, and shows what it left: taken one at a time, none is lost.
    private val using = Mutex()

    init {
        launchGuarded(::logError) {
            preferencesStore.observe().collect { preferences ->
                reduce {
                    it.copy(
                        isOn = preferences.chatMemory,
                        asksBeforePages = preferences.asksBeforePages
                    )
                }
            }
        }

        launchGuarded(::logError) { load() }
    }

    override fun handleIntent(intent: MemorySettingsIntent) {
        when (intent) {
            MemorySettingsIntent.OnShown -> {
                launchGuarded(::logError) { load() }
            }

            MemorySettingsIntent.OnToggle -> {
                changePreferences { it.copy(chatMemory = !it.chatMemory) }
            }

            MemorySettingsIntent.OnPagesAskToggle -> {
                changePreferences { it.copy(asksBeforePages = !it.asksBeforePages) }
            }

            is MemorySettingsIntent.OnFieldCommit -> {
                commit(intent.field, intent.value)
            }

            is MemorySettingsIntent.OnForget -> {
                edit { MemoryEdit.forgotten(it, intent.text) }
            }

            MemorySettingsIntent.OnForgetAll -> {
                reduce { it.copy(isForgetting = true) }
            }

            MemorySettingsIntent.OnForgetAllCancel -> {
                reduce { it.copy(isForgetting = false) }
            }

            MemorySettingsIntent.OnForgetAllConfirm -> {
                launchGuarded(::logError) { forgetAll() }
            }

            is MemorySettingsIntent.OnFlushRequest -> {
                launchGuarded(::logError) {
                    using.withLock { intent.done.complete(Unit) }
                }
            }
        }
    }

    private fun changePreferences(change: (AppPreferences) -> AppPreferences) {
        launchGuarded(::logError) { preferencesStore.update(change) }
    }

    private suspend fun load() {
        val vault = vaultPath ?: return

        val folders = noteScanner
            .scan(vault)
            .valueOrNull()
            ?.folders
            .orEmpty()
            .map { it.value }
            .sorted()

        reduce { it.copy(folders = folders) }
        using.withLock { read(vault)?.let(::show) }
    }

    // The memory's note, empty when there is none yet. One that cannot be read is null, and said: taken for an empty
    // one, the next change would be written over it.
    private suspend fun read(vault: String): String? {
        val read = noteContentStore.readText(vault, pathIn(vault))
        if (read.errorOrNull() is NotesError.EntryMissing) return ""
        if (read is Outcome.Failure) reduce { it.copy(hasFailed = true) }
        return read.valueOrNull()
    }

    // An older vault has it in "Notekea".
    private suspend fun pathIn(vault: String): RelativePath = noteFileOperations.placeOf(vault, MemoryNote.PATH)

    private fun show(text: String) {
        val fields = MemoryField.entries.associateWith {
            MemoryEdit.fieldOf(text, it.section, it.prefix)
        }

        val lines = MemoryNote.linesOf(text)

        val learnt = lines.filterNot { line ->
            MemoryField.entries.any {
                line.section == it.section && line.text.startsWith(it.prefix)
            }
        }

        reduce { it.copy(fields = fields, lines = learnt, leftOut = MemoryLines.leftOut(lines).toSet()) }
    }

    private fun commit(field: MemoryField, value: String) {
        edit { note ->
            MemoryEdit.withField(
                note,
                field.section,
                field.prefix,
                value,
                originOf()
            )
        }
    }

    // The memory's note read, changed and written whole; made when missing, with its folder.
    private fun edit(change: (String) -> String) {
        val vault = vaultPath ?: return

        launchGuarded(::logError) {
            using.withLock {
                val before = read(vault) ?: return@withLock
                val after = change(before)
                if (after == before) return@withLock

                val written = if (before.isEmpty()) {
                    noteFileOperations.createFolder(vault, MemoryNote.FOLDER)
                    noteContentStore.write(vault, pathIn(vault), after)
                } else {
                    noteContentStore.replace(vault, pathIn(vault), before, after)
                }

                reduce { it.copy(hasFailed = written is Outcome.Failure) }
                if (written is Outcome.Success) show(after)
            }
        }
    }

    // Through the trash, which makes its folder and picks a free name.
    private suspend fun forgetAll() {
        val vault = vaultPath ?: return

        using.withLock {
            val isTrashed = noteTrash.moveToTrash(vault, pathIn(vault))

            reduce {
                it.copy(
                    isForgetting = false,
                    hasFailed = !isTrashed
                )
            }

            read(vault)?.let(::show)
        }
    }

    // When and how a field was written, kept as its line's hidden comment: "2026-11-15, settings".
    private fun originOf(): String = "${CalendarDate.today(localCalendar, clock).iso}$ORIGIN"

    private fun logError(throwable: Throwable) {
        logger.w(throwable) { FAILED_MESSAGE }
        reduce { it.copy(hasFailed = true) }
    }

    private companion object {
        const val ORIGIN = ", settings"
        const val FAILED_MESSAGE = "The chat's memory could not be read or written"
    }
}
