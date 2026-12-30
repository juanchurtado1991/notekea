package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.feature.tree.presentation.model.VaultTreeIntent

internal class TreeDays(
    private val host: TreeHost,
    private val vaultPath: String,
    private val days: DailyNoteTools
) {
    private val dailyNotes = DailyNotes()
    private var settings = DailyNoteSettings.DEFAULT

    // Compared by identity, so moving through the tree does not reread every note name.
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

    private fun openToday(newDay: CalendarDate? = null) {
        closeQuestion()

        host.launch {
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
