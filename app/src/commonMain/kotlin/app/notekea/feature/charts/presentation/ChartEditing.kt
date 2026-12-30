package app.notekea.feature.charts.presentation

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.text.KeepUnsavedTextUseCase
import app.notekea.feature.charts.domain.Chart
import app.notekea.feature.charts.domain.ChartCodec
import app.notekea.feature.charts.domain.ChartEdits
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class ChartEditing(
    private val host: ChartsHost,
    private val vaultPath: String,
    private val store: NoteContentStore,
    private val keepUnsaved: KeepUnsavedTextUseCase,
    private val codec: ChartCodec
) {
    private var open: Set<RelativePath> = emptySet()

    private val embeds = mutableListOf<RelativePath>()
    private val saves = mutableMapOf<RelativePath, Job>()
    private val histories = mutableMapOf<RelativePath, ChartHistory>()

    private val dirty = mutableSetOf<RelativePath>()

    private val onDisk = mutableMapOf<RelativePath, String>()

    // Charts moved while shown: their editors and embeds may still name the old path.
    private val moves = mutableMapOf<RelativePath, RelativePath>()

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

    fun moved(from: RelativePath, to: RelativePath) {
        host.launchLogged(MOVE_FAILED) {
            saving.withLock {
                val drawn = host.state.value.drawn.keys
                    .filter { it.isWithin(from) }
                drawn.forEach { follow(it, it.rebased(from, to)) }
            }
        }
    }

    // An edit saved between a move and its notice finds no file; it is matched by the file's content.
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

    private fun isUnsaved(path: RelativePath): Boolean {
        val text = onDisk[path] ?: return false
        return codec.read(text) != host.state.value.drawn[path]
    }

    private fun placeOf(path: RelativePath): RelativePath = generateSequence(path) { moves[it] }.last()

    fun reread() = (open + embeds).forEach(::read)

    private fun isShown(path: RelativePath) = path in open || path in embeds

    private fun shown(path: RelativePath) {
        moves -= path
        if (path !in host.state.value.drawn) read(path)
    }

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

    private fun read(path: RelativePath) {
        if (path in dirty) return

        host.launchLogged(OPEN_FAILED) {
            saving.withLock { load(path) }
        }
    }

    // An edit made during the read is kept; so is a chart whose file is gone, which may have moved.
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

    suspend fun saveAll(): Boolean {
        dirty.toList().forEach { save(it) }
        return dirty.isEmpty()
    }

    /**
     * Returns only after a non-cancellable save; a refused change stays pending, and a deleted or renamed file is not
     * recreated.
     */
    suspend fun save(path: RelativePath): Outcome<Unit, NotesError> = withContext(NonCancellable) {
        saving.withLock {
            val chart = host.state.value.drawn[path]
            if (path !in dirty || chart == null) return@withLock Outcome.Success(Unit)

            val written = write(path, chart)
            val isClash = written.errorOrNull() is NotesError.ChangedOnDisk

            val saved = when {
                isClash -> setAside(path, chart)
                written.errorOrNull() is NotesError.EntryMissing -> Outcome.Success(Unit)
                else -> written
            }

            val isLatest = host.state.value.drawn[path] === chart
            if (saved is Outcome.Success && isLatest) dirty -= path
            if (isClash) load(path)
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
