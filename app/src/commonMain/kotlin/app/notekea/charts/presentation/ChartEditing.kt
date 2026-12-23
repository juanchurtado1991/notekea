package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartEdits
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The charts shown, open in tabs or embedded in notes, for [ChartsViewModel]: each read once however many show it and
 * let go when none does, edited with its undo, and saved a moment after the last change
 * ([ChartsViewModel.SAVE_DELAY_MILLIS]).
 */
internal class ChartEditing(
    private val host: ChartsHost,
    private val vaultPath: String,
    private val store: NoteContentStore,
    private val codec: ChartCodec
) {
    private var open: Set<RelativePath> = emptySet()

    // Once for each place in the notes that shows it.
    private val embeds = mutableListOf<RelativePath>()
    private val saves = mutableMapOf<RelativePath, Job>()
    private val histories = mutableMapOf<RelativePath, ChartHistory>()

    // The charts whose file does not have their last change yet.
    private val dirty = mutableSetOf<RelativePath>()

    // One write at a time: of two of the same chart, the older must not be the one that stays.
    private val saving = Mutex()

    fun opened(open: Set<RelativePath>) {
        val before = this.open
        this.open = open
        (open - before).forEach(::shown)
        (before - open).forEach(::left)
    }

    fun embedded(path: RelativePath, isShown: Boolean) {
        if (isShown) {
            embeds += path
            shown(path)
        } else {
            embeds -= path
            left(path)
        }
    }

    /** The charts shown as their files are now: the chat or another app may have drawn one again. */
    fun reread() = (open + embeds).forEach(::read)

    private fun isShown(path: RelativePath) = path in open || path in embeds

    private fun shown(path: RelativePath) {
        if (path !in host.state.value.drawn) read(path)
    }

    // Shown nowhere, it is saved and let go; with a change the disk refused it stays, to be saved later.
    private fun left(path: RelativePath) {
        if (isShown(path)) return
        saves.remove(path)?.cancel()

        host.launchLogged(SAVE_FAILED) {
            save(path)
            if (path in dirty || isShown(path)) return@launchLogged
            histories.remove(path)
            host.reduce { it.copy(drawn = it.drawn - path) }
        }
    }

    // A chart with a change waiting to be saved keeps it; one drawn otherwise in its file starts its undo over.
    private fun read(path: RelativePath) {
        if (path in dirty) return

        host.launchLogged(OPEN_FAILED) {
            val chart = host.read(path)
            if (path in dirty || !isShown(path)) return@launchLogged
            if (chart != host.state.value.drawn[path]) histories.remove(path)

            host.reduce {
                if (chart == null) {
                    it.copy(drawn = it.drawn - path, unreadable = it.unreadable + path)
                } else {
                    it.copy(drawn = it.drawn + (path to chart), unreadable = it.unreadable - path)
                }
            }
        }
    }

    fun edit(intent: ChartsIntent.OnEdit) {
        val path = intent.path
        val chart = host.state.value.drawn[path] ?: return
        val edited = ChartEdits.of(chart, intent.edit)
        if (edited == chart) return
        histories.getOrPut(key = path) { ChartHistory() }.record(chart, intent.edit)
        change(path, edited)
    }

    fun undo(path: RelativePath) = travel(path) { history, chart ->
        history.undo(chart)
    }

    fun redo(path: RelativePath) = travel(path) { history, chart ->
        history.redo(chart)
    }

    fun dragEnded(path: RelativePath) {
        histories[path]?.end()
    }

    private fun travel(path: RelativePath, step: (ChartHistory, Chart) -> Chart?) {
        val chart = host.state.value.drawn[path] ?: return
        val history = histories[path] ?: return
        step(history, chart)?.let { change(path, it) }
    }

    // [chart] shown in its editor, and saved a moment after the last change.
    private fun change(path: RelativePath, chart: Chart) {
        host.reduce { it.copy(drawn = it.drawn + (path to chart)) }
        dirty += path
        saves[path]?.cancel()
        saves[path] = host.launchLogged(SAVE_FAILED) {
            delay(ChartsViewModel.SAVE_DELAY_MILLIS)
            save(path)
        }
    }

    /** Writes every change waiting to be saved; whether the disk took them all. */
    suspend fun saveAll(): Boolean {
        dirty.toList().forEach { save(it) }
        return dirty.isEmpty()
    }

    /**
     * Writes [path]'s change waiting to be saved, whole even when who asked ends meanwhile. One the disk refuses still
     * waits, and is said; one whose file is gone (deleted, renamed) is not written back.
     */
    suspend fun save(path: RelativePath): Outcome<Unit, NotesError> = withContext(NonCancellable) {
        saving.withLock {
            val chart = host.state.value.drawn[path]
            if (path !in dirty || chart == null) return@withLock Outcome.Success(Unit)

            val written = replaced(path, chart)
            val isGone = written.errorOrNull() is NotesError.EntryMissing
            val saved = if (isGone) Outcome.Success(Unit) else written

            val isLatest = host.state.value.drawn[path] === chart
            if (saved is Outcome.Success && isLatest) dirty -= path
            // Another chart the disk refused still waits: this one saved does not take its notice away.
            host.reduce { state ->
                state.copy(saveError = saved.errorOrNull() ?: state.saveError.takeIf { dirty.isNotEmpty() })
            }
            saved
        }
    }

    // Replaced and never made: a chart that moves away meanwhile is not left behind in its old place.
    private suspend fun replaced(path: RelativePath, chart: Chart): Outcome<Unit, NotesError> =
        when (val held = store.readText(vaultPath, path)) {
            is Outcome.Failure -> held
            is Outcome.Success -> store.replace(vaultPath, path, held.value, codec.write(chart))
        }

    private companion object {
        const val OPEN_FAILED = "A chart could not be opened"
        const val SAVE_FAILED = "A chart could not be saved"
    }
}
