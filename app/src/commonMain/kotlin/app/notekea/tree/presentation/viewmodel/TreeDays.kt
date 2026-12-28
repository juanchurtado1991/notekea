package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState

/**
 * Daily notes in the sidebar: "Today" opens today's note, creating it first if needed, and a
 * selected daily note knows the daily notes before and after it, to step through them.
 */
internal class TreeDays(
    private val host: TreeHost,
    private val vaultPath: String,
    private val days: DailyNoteTools
) {
    private val dailyNotes = DailyNotes()
    private var settings = DailyNoteSettings.DEFAULT

    // What the day neighbors were last found for (the notes by identity), so moving through the tree does not read
    // every note name again.
    private var inputs: Triple<Any?, Any?, DailyNoteSettings>? = null

    suspend fun loadSettings() = use(days.vaultSettings.dailyNotesOrDefault(vaultPath))

    private fun use(read: DailyNoteSettings) {
        settings = read
        host.reduce { it.copy(dailyFolder = settings.folder) }
    }

    fun onIntent(intent: VaultTreeIntent.Day) {
        when (intent) {
            is VaultTreeIntent.OnDayStep -> step(intent.step)
            VaultTreeIntent.OnTodayCancel -> closeQuestion()
            VaultTreeIntent.OnTodayClick -> openToday()
            VaultTreeIntent.OnTodayCreate -> openToday(askedDay())
        }
    }

    private fun askedDay() = host.state.value.unclearToday
        ?.day

    /** Finds the selected note's day neighbors when the selection, the notes or the settings changed. */
    fun update() {
        val current = host.state.value
        val last = inputs

        val isSame =
            last != null &&
                last.first == current.selectedPath &&
                last.second === current.tree.notes &&
                last.third == settings

        if (isSame) return
        inputs = Triple(current.selectedPath, current.tree.notes, settings)

        val neighbors = current.selectedPath?.let {
            dailyNotes.neighborsOf(it, current.tree.notes.keys, settings)
        }

        if (neighbors != current.dayNeighbors) {
            host.reduce { it.copy(dayNeighbors = neighbors) }
        }
    }

    /**
     * Today's daily note, with the settings read again: Obsidian may have changed them since the vault opened. While
     * today is [newDay], a new one is made though another may be it.
     */
    private fun openToday(newDay: CalendarDate? = null) {
        closeQuestion()

        host.launch {
            // Read once for both: where days are named it lists the vault and tries the calendars' names.
            val read = days.vaultSettings.dailyNotesForNew(vaultPath)
            use(read)
            val outcome = days.openDailyNote(vaultPath, read = read, newDay = newDay)
            host.updateTree { reduceFollowedLink(it, outcome) }
            host.open(outcome.valueOrNull()?.path)
        }
    }

    private fun closeQuestion() = host.reduce { it.copy(unclearToday = null) }

    private fun step(step: Int) {
        val neighbors = host.state.value.dayNeighbors ?: return
        val target = (if (step < 0) neighbors.previous else neighbors.next) ?: return
        host.reveal(target)
    }
}
