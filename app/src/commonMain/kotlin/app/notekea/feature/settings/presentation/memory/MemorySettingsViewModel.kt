package app.notekea.feature.settings.presentation.memory

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.memory.domain.MemoryEdit
import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.NoteScanner
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.settings.domain.NoteTrash
import kotlin.time.Clock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MemorySettingsViewModel(
    private val noteContentStore: NoteContentStore,
    private val noteFileOperations: NoteFileOperations,
    private val noteTrash: NoteTrash,
    private val noteScanner: NoteScanner,
    private val preferencesStore: AppPreferencesStore,
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val vaultPath: String?
) : BaseViewModel<MemorySettingsState, MemorySettingsIntent, Nothing>(MemorySettingsState(vaultPath != null)) {

    private val using = Mutex()

    init {
        launchGuarded(::logError) {
            preferencesStore.observe().collect { preferences ->
                reduce {
                    it.copy(isOn = preferences.chatMemory, asksBeforePages = preferences.asksBeforePages)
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
                reduce { it.copy(isForgetting = false) }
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

    // Null when unreadable: taken for an empty note, the next change would overwrite it.
    private suspend fun read(vault: String): String? {
        val read = noteContentStore.readText(vault, pathIn(vault))
        val isMissing = read.errorOrNull() is NotesError.EntryMissing
        reduce { it.copy(hasFailed = read is Outcome.Failure && !isMissing) }
        return if (isMissing) "" else read.valueOrNull()
    }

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

    private suspend fun forgetAll() {
        val vault = vaultPath ?: return

        using.withLock {
            val error = noteTrash.moveToTrash(vault, pathIn(vault)).errorOrNull()
            read(vault)?.let(::show)
            if (error != null && error !is NotesError.EntryMissing) reduce { it.copy(hasFailed = true) }
        }
    }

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
