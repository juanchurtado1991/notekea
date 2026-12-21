package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartEdits
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The charts open in tabs or embedded in notes, for [ChartsViewModel]: each read when it shows and let go when it no
 * longer does, edited with its undo, and saved a moment after the last change ([ChartsViewModel.SAVE_DELAY_MILLIS]).
 */
internal class ChartEditing(
    private val host: ChartsHost,
    private val vaultPath: String,
    private val store: NoteContentStore,
    private val files: NoteFileOperations,
    private val codec: ChartCodec,
    private val closing: CoroutineScope
) {
    private val saves = mutableMapOf<RelativePath, Job>()
    private val histories = mutableMapOf<RelativePath, ChartHistory>()
    private val dirty = mutableSetOf<RelativePath>()

    // A chart no pane shows is saved and let go, read again when it opens: another app may change it meanwhile.
    fun shown(open: Set<RelativePath>) {
        val opened = host.state.value.open.keys
        (open - opened).forEach { opened(path = it) }
        (opened - open).forEach { closed(path = it) }
    }

    // A chart open with no change waiting to be saved shows its file as it is now, its undo starting over: drawn
    // again by the chat or another app, the old drawing in the editor would be saved over it at the next edit.
    fun reread() {
        host
            .state
            .value
            .open
            .keys
            .filter {
                it !in dirty
            }
            .forEach { path ->
                host.launchLogged(message = OPEN_FAILED) {
                    val chart = host.read(path = path) ?: return@launchLogged
                    val isKept = path in dirty || chart == host.state.value.open[path]
                    if (isKept) return@launchLogged
                    histories.remove(key = path)
                    host.reduce { it.copy(open = it.open + (path to chart)) }
                }
            }
    }

    private fun closed(path: RelativePath) {
        val chart = host.state.value.open[path]
        saves.remove(key = path)?.cancel()
        histories.remove(key = path)

        host.reduce {
            it.copy(
                open = it.open - path,
                embedded = embeddedAfter(embedded = it.embedded, path = path, chart = chart)
            )
        }

        if (chart != null && dirty.remove(element = path)) {
            host.launchLogged(message = SAVE_FAILED) { write(path, chart) }
        }
    }

    // A note that embeds the chart closed shows it as it was last edited, not as it was first read.
    private fun embeddedAfter(
        embedded: Map<RelativePath, Chart>,
        path: RelativePath,
        chart: Chart?
    ): Map<RelativePath, Chart> = if (chart != null && path in embedded) {
        embedded + (path to chart)
    } else {
        embedded
    }

    fun embed(paths: List<RelativePath>) {
        host.launchLogged(message = OPEN_FAILED) {
            val read = paths.mapNotNull { path ->
                host.read(path = path)?.let {
                    path to it
                }
            }

            host.reduce { it.copy(embedded = it.embedded + read) }
        }
    }

    private fun opened(path: RelativePath) {
        host.launchLogged(message = OPEN_FAILED) {
            val chart = host.read(path = path)

            host.reduce { current ->
                if (chart == null) {
                    current.copy(unreadable = current.unreadable + path)
                } else {
                    current.copy(open = current.open + (path to chart))
                }
            }
        }
    }

    fun edit(intent: ChartsIntent.OnEdit) {
        val path = intent.path
        val chart = host.state.value.open[path] ?: return
        val edited = ChartEdits.of(chart = chart, edit = intent.edit)
        if (edited == chart) return
        histories.getOrPut(key = path) { ChartHistory() }.record(before = chart, edit = intent.edit)
        show(path = path, chart = edited)
    }

    fun undo(path: RelativePath) = travel(path = path) { history, chart ->
        history.undo(current = chart)
    }

    fun redo(path: RelativePath) = travel(path = path) { history, chart ->
        history.redo(current = chart)
    }

    fun dragEnded(path: RelativePath) {
        histories[path]?.end()
    }

    private fun travel(path: RelativePath, step: (ChartHistory, Chart) -> Chart?) {
        val chart = host.state.value.open[path] ?: return
        val history = histories[path] ?: return
        step(history, chart)?.let { show(path = path, chart = it) }
    }

    // [chart] shown in its editor, and saved a moment after the last change.
    private fun show(path: RelativePath, chart: Chart) {
        host.reduce { it.copy(open = it.open + (path to chart)) }
        dirty += path
        saves[path]?.cancel()
        saves[path] = host.launchLogged(message = SAVE_FAILED) { saveLater(path = path) }
    }

    /**
     * Writes [path]'s change waiting to be saved now, before the tree renames its file: written later, it would go to
     * the old path, gone by then, and be lost.
     */
    suspend fun saveNow(path: RelativePath) {
        val chart = host.state.value.open[path] ?: return
        if (!dirty.remove(element = path)) return
        saves.remove(key = path)?.cancel()
        write(path = path, chart = chart)
    }

    private suspend fun saveLater(path: RelativePath) {
        delay(timeMillis = ChartsViewModel.SAVE_DELAY_MILLIS)
        val latest = host.state.value.open[path] ?: return

        // Waiting to be saved until written ([reread]), unless edited again meanwhile.
        write(path = path, chart = latest)
        if (host.state.value.open[path] === latest) dirty.remove(element = path)
    }

    // Written whole, even when the window closes meanwhile; a chart whose file is gone (deleted, renamed) is not
    // written back.
    private suspend fun write(
        path: RelativePath,
        chart: Chart
    ) = withContext(context = NonCancellable) {
        if (!files.exists(vaultPath = vaultPath, path = path)) return@withContext

        store.write(
            vaultPath = vaultPath,
            path = path,
            content = codec.write(chart = chart)
        )
    }

    /** The window closes: the changes not saved yet are, outside the view model's scope, which ends now. */
    fun saveOnClose() {
        val unsaved = host.state.value.open.filterKeys {
            it in dirty
        }

        dirty.clear()

        if (unsaved.isNotEmpty()) {
            closing.launch {
                unsaved.forEach { (path, chart) -> write(path, chart) }
            }
        }
    }

    private companion object {
        const val OPEN_FAILED = "A chart could not be opened"
        const val SAVE_FAILED = "A chart could not be saved"
    }
}
