package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartEdits
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.KeepUnsavedTextUseCase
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
 * ([ChartsViewModel.SAVE_DELAY_MILLIS]). A file changed outside is never written over: the change made here goes to a
 * copy beside it ([keepUnsaved]).
 */
internal class ChartEditing(
    private val host: ChartsHost,
    private val vaultPath: String,
    private val store: NoteContentStore,
    private val keepUnsaved: KeepUnsavedTextUseCase,
    private val codec: ChartCodec
) {
    private var open: Set<RelativePath> = emptySet()

    // Once for each place in the notes that shows it.
    private val embeds = mutableListOf<RelativePath>()
    private val saves = mutableMapOf<RelativePath, Job>()
    private val histories = mutableMapOf<RelativePath, ChartHistory>()

    // The charts whose file does not have their last change yet.
    private val dirty = mutableSetOf<RelativePath>()

    // What the file of each chart drawn held when last read or written.
    private val onDisk = mutableMapOf<RelativePath, String>()

    // Where the charts moved while shown are now: their editors and embeds may still name the old place.
    private val moves = mutableMapOf<RelativePath, RelativePath>()

    // One read or write at a time: of two of the same chart, the older must not be the one that stays.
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

    /** The charts at [from], or in that folder, are now at [to]: what is being edited goes with them. */
    fun moved(from: RelativePath, to: RelativePath) {
        host.launchLogged(MOVE_FAILED) {
            saving.withLock {
                val drawn = host.state.value.drawn.keys
                    .filter { it.isWithin(from) }
                drawn.forEach { follow(it, it.rebased(from, to)) }
            }
        }
    }

    // An edit whose save came between the move and its notice found no file: it is told by what the file held.
    private fun follow(from: RelativePath, to: RelativePath) {
        val chart = host.state.value.drawn
            .getValue(from)
        val isUnsaved = isUnsaved(from)
        val text = onDisk.remove(from) ?: return

        moves -= to
        moves[from] = to
        onDisk[to] = text
        histories.remove(from)?.let { histories[to] = it }
        saves.remove(from)?.cancel()
        dirty -= from
        host.reduce { it.copy(drawn = it.drawn - from + (to to chart)) }

        if (isUnsaved) {
            dirty += to
            saveSoon(to)
        }
    }

    // Whether the chart drawn at [path] is not what its file held.
    private fun isUnsaved(path: RelativePath): Boolean {
        val text = onDisk[path] ?: return false
        return codec.read(text) != host.state.value.drawn[path]
    }

    private fun placeOf(path: RelativePath): RelativePath = generateSequence(path) { moves[it] }.last()

    /** The charts shown as their files are now: the chat or another app may have drawn one again. */
    fun reread() = (open + embeds).forEach(::read)

    private fun isShown(path: RelativePath) = path in open || path in embeds

    private fun shown(path: RelativePath) {
        moves -= path
        if (path !in host.state.value.drawn) read(path)
    }

    // Shown nowhere, it is saved and let go; with a change the disk refused it stays, to be saved later.
    private fun left(shownAt: RelativePath) {
        val path = placeOf(shownAt)
        if (isShown(shownAt) || isShown(path)) return
        saves.remove(path)?.cancel()

        host.launchLogged(SAVE_FAILED) {
            save(path)
            if (path in dirty || isShown(path)) return@launchLogged
            histories.remove(path)
            onDisk.remove(path)
            host.reduce { it.copy(drawn = it.drawn - path) }
        }
    }

    // A chart with a change waiting to be saved keeps it; one drawn otherwise in its file starts its undo over.
    private fun read(path: RelativePath) {
        if (path in dirty) return

        host.launchLogged(OPEN_FAILED) {
            saving.withLock { load(path) }
        }
    }

    // Edited while its file was read, the chart keeps the edit and the text it was made over; so does one whose file is
    // gone, which may have moved with the notice still to come ([moved]).
    private suspend fun load(path: RelativePath) {
        val text = store.read(vaultPath, path)
        val chart = text?.let { codec.read(it) }
        if (path in dirty || !isShown(path)) return
        if (text == null && isUnsaved(path)) return
        if (chart != host.state.value.drawn[path]) histories.remove(path)

        if (chart == null) {
            onDisk.remove(path)
            host.reduce { it.copy(drawn = it.drawn - path, unreadable = it.unreadable + path) }
        } else {
            onDisk[path] = text
            host.reduce { it.copy(drawn = it.drawn + (path to chart), unreadable = it.unreadable - path) }
        }
    }

    fun edit(intent: ChartsIntent.OnEdit) {
        val path = placeOf(intent.path)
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
        histories[placeOf(path)]?.end()
    }

    private fun travel(shownAt: RelativePath, step: (ChartHistory, Chart) -> Chart?) {
        val path = placeOf(shownAt)
        val chart = host.state.value.drawn[path] ?: return
        val history = histories[path] ?: return
        step(history, chart)?.let { change(path, it) }
    }

    // [chart] shown in its editor, and saved a moment after the last change.
    private fun change(path: RelativePath, chart: Chart) {
        host.reduce { it.copy(drawn = it.drawn + (path to chart)) }
        dirty += path
        saveSoon(path)
    }

    private fun saveSoon(path: RelativePath) {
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

            val written = write(path, chart)
            val isClash = written.errorOrNull() is NotesError.ChangedOnDisk

            val saved = when {
                isClash -> setAside(path, chart)

                // Deleted or moved away meanwhile, it is not made again in its old place.
                written.errorOrNull() is NotesError.EntryMissing -> Outcome.Success(Unit)

                else -> written
            }

            val isLatest = host.state.value.drawn[path] === chart
            if (saved is Outcome.Success && isLatest) dirty -= path
            if (isClash) load(path)
            // Another chart the disk refused still waits: this one saved does not take its notice away.
            host.reduce { state ->
                state.copy(saveError = saved.errorOrNull() ?: state.saveError.takeIf { dirty.isNotEmpty() })
            }
            saved
        }
    }

    private suspend fun write(path: RelativePath, chart: Chart): Outcome<Unit, NotesError> {
        val text = codec.write(chart)
        val written = store.replace(vaultPath, path, onDisk.getValue(path), text)
        if (written is Outcome.Success) onDisk[path] = text
        return written
    }

    private suspend fun setAside(path: RelativePath, chart: Chart): Outcome<Unit, NotesError> =
        keepUnsaved(vaultPath, path, codec.write(chart)).map { copy ->
            host.emit(ChartsEffect.UnsavedKept(path, copy))
        }

    private companion object {
        const val OPEN_FAILED = "A chart could not be opened"
        const val MOVE_FAILED = "A chart that moved could not be followed"
        const val SAVE_FAILED = "A chart could not be saved"
    }
}
