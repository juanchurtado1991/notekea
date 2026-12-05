package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartEdits
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.createUnderFreeName
import app.notekea.core.presentation.BaseViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The charts of the vault at [vaultPath]: the list of its `.canvas` files, a new chart under the first free name, and
 * each chart open in a tab, every change saved to its file a moment after the last ([SAVE_DELAY_MILLIS]).
 */
class ChartsViewModel(
    private val vaultPath: String,
    private val store: NoteContentStore,
    private val files: NoteFileOperations,
    private val codec: ChartCodec,
    private val closing: CoroutineScope
) : BaseViewModel<ChartsState, ChartsIntent, ChartsEffect>(initialState = ChartsState()) {
    private var isListShown = false
    private val saves = mutableMapOf<RelativePath, Job>()
    private val histories = mutableMapOf<RelativePath, ChartHistory>()
    private val dirty = mutableSetOf<RelativePath>()

    override fun handleIntent(intent: ChartsIntent) {
        when (intent) {
            is ChartsIntent.OnFilesChange -> {
                filesChanged(paths = intent.paths)
            }

            is ChartsIntent.OnShownChange -> {
                shown(intent = intent)
            }

            ChartsIntent.OnCreate -> {
                create()
            }

            is ChartsIntent.OnEmbed -> {
                if (intent.path !in state.value.embedded) embed(paths = listOf(intent.path))
            }

            is ChartsIntent.OnOpen -> {
                emit(effect = ChartsEffect.OpenChart(path = intent.path))
            }

            is ChartsIntent.OnEdit -> {
                edit(intent = intent)
            }

            is ChartsIntent.OnUndo -> {
                travel(path = intent.path) { history, chart -> history.undo(current = chart) }
            }

            is ChartsIntent.OnRedo -> {
                travel(path = intent.path) { history, chart -> history.redo(current = chart) }
            }

            is ChartsIntent.OnDragEnd -> {
                histories[intent.path]?.end()
            }
        }
    }

    private fun filesChanged(paths: List<RelativePath>) {
        val sorted = paths.sortedBy { it.value.lowercase() }
        reduce { it.copy(paths = sorted) }
        if (isListShown) list()
        embed(paths = state.value.embedded.keys.toList())
    }

    // A chart no pane shows is saved and let go, read again when it opens: another app may change it meanwhile.
    private fun shown(intent: ChartsIntent.OnShownChange) {
        isListShown = intent.isListShown
        if (isListShown) list()
        val opened = state.value.open.keys
        (intent.open - opened).forEach { opened(path = it) }
        (opened - intent.open).forEach { closed(path = it) }
    }

    private fun closed(path: RelativePath) {
        val chart = state.value.open[path]
        saves.remove(key = path)?.cancel()
        histories.remove(key = path)

        reduce {
            it.copy(
                open = it.open - path,
                embedded = embeddedAfter(embedded = it.embedded, path = path, chart = chart)
            )
        }

        if (chart != null && dirty.remove(element = path)) {
            launchLogged(message = SAVE_FAILED) { write(path, chart) }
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

    private fun list() {
        val paths = state.value.paths

        launchLogged(message = LIST_FAILED) {
            val listed = mutableMapOf<RelativePath, Chart>()
            val unreadable = mutableSetOf<RelativePath>()

            for (path in paths) {
                val chart = read(path = path)
                if (chart == null) unreadable += path else listed[path] = chart
            }

            reduce { it.copy(listed = listed, unreadable = unreadable, isLoading = false) }
        }
    }

    private fun embed(paths: List<RelativePath>) {
        launchLogged(message = OPEN_FAILED) {
            val read = paths.mapNotNull { path ->
                read(path = path)?.let {
                    path to it
                }
            }

            reduce { it.copy(embedded = it.embedded + read) }
        }
    }

    private fun opened(path: RelativePath) {
        launchLogged(message = OPEN_FAILED) {
            val chart = read(path = path)

            reduce { current ->
                if (chart == null) {
                    current.copy(unreadable = current.unreadable + path)
                } else {
                    current.copy(open = current.open + (path to chart))
                }
            }
        }
    }

    private fun create() {
        launchLogged(message = CREATE_FAILED) {
            val created = createUnderFreeName(
                noteFileOperations = files,
                vaultPath = vaultPath,
                folder = RelativePath.ROOT,
                baseName = ChartFile.NEW_NAME,
                extension = ChartFile.EXTENSION,
                createAt = ::createFile
            )

            val path = (created as? Outcome.Success)?.value ?: return@launchLogged
            val empty = ChartFile.EMPTY
            store.write(vaultPath = vaultPath, path = path, content = empty)

            reduce { current ->
                current.copy(
                    paths = current.paths + path,
                    open = current.open + (path to Chart.EMPTY)
                )
            }

            emit(effect = ChartsEffect.OpenChart(path = path))
        }
    }

    private suspend fun createFile(path: RelativePath) =
        files.createFile(vaultPath = vaultPath, path = path)

    private fun edit(intent: ChartsIntent.OnEdit) {
        val path = intent.path
        val chart = state.value.open[path] ?: return
        val edited = ChartEdits.of(chart = chart, edit = intent.edit)
        if (edited == chart) return
        histories.getOrPut(key = path) { ChartHistory() }.record(before = chart, edit = intent.edit)
        show(path = path, chart = edited)
    }

    private fun travel(path: RelativePath, step: (ChartHistory, Chart) -> Chart?) {
        val chart = state.value.open[path] ?: return
        val history = histories[path] ?: return
        step(history, chart)?.let { show(path = path, chart = it) }
    }

    // [chart] shown in its editor, and saved a moment after the last change.
    private fun show(path: RelativePath, chart: Chart) {
        reduce { it.copy(open = it.open + (path to chart)) }
        dirty += path
        saves[path]?.cancel()
        saves[path] = launchLogged(message = SAVE_FAILED) { saveLater(path = path) }
    }

    private suspend fun saveLater(path: RelativePath) {
        delay(timeMillis = SAVE_DELAY_MILLIS)
        val latest = state.value.open[path] ?: return
        dirty.remove(element = path)
        write(path = path, chart = latest)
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

    // The window closes: the changes not saved yet are, outside the view model's scope, which ends now.
    override fun onCleared() {
        val unsaved = state.value.open.filterKeys {
            it in dirty
        }

        dirty.clear()

        if (unsaved.isNotEmpty()) {
            closing.launch {
                unsaved.forEach { (path, chart) -> write(path, chart) }
            }
        }

        super.onCleared()
    }

    private suspend fun read(path: RelativePath): Chart? {
        val text = store.read(vaultPath = vaultPath, path = path) ?: return null
        return codec.read(json = text)
    }

    companion object {
        const val SAVE_DELAY_MILLIS = 600L
        private const val LIST_FAILED = "Charts could not be listed"
        private const val OPEN_FAILED = "A chart could not be opened"
        private const val CREATE_FAILED = "A chart could not be created"
        private const val SAVE_FAILED = "A chart could not be saved"
    }
}
