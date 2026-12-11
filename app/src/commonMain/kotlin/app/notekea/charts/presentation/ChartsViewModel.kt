package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartEdits
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.createUnderFreeName
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import app.notekea.core.presentation.BaseViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The charts of the vault at [vaultPath]: the list of its `.canvas` files, a new chart under the name given, and
 * each chart open in a tab, every change saved to its file a moment after the last ([SAVE_DELAY_MILLIS]).
 */
class ChartsViewModel(
    private val vaultPath: String,
    private val store: NoteContentStore,
    private val files: NoteFileOperations,
    private val codec: ChartCodec,
    private val validateFileName: ValidateFileNameUseCase,
    private val findLinkers: FindLinkersUseCase,
    private val closing: CoroutineScope
) : BaseViewModel<ChartsState, ChartsIntent, ChartsEffect>(initialState = ChartsState()) {
    private var isListShown = false
    private var listing: Job? = null
    private var notes: Collection<NoteEntry> = emptyList()
    private var attachments: Collection<RelativePath> = emptyList()
    private val saves = mutableMapOf<RelativePath, Job>()
    private val histories = mutableMapOf<RelativePath, ChartHistory>()
    private val dirty = mutableSetOf<RelativePath>()

    override fun handleIntent(intent: ChartsIntent) {
        when (intent) {
            is ChartsIntent.OnFilesChange -> {
                attachments = intent.attachments
                filesChanged(paths = intent.attachments.filter { it.isChart })
            }

            is ChartsIntent.OnNotesChange -> {
                notes = intent.notes
                if (isListShown) list()
            }

            is ChartsIntent.OnShownChange -> {
                shown(intent = intent)
            }

            ChartsIntent.OnCreate -> {
                reduce { it.copy(isNaming = true, nameError = null) }
            }

            is ChartsIntent.OnCreateNamed -> {
                create(name = intent.name)
            }

            ChartsIntent.OnNameDismiss -> {
                reduce { it.copy(isNaming = false, nameError = null) }
            }

            is ChartsIntent.OnRenameRequest -> {
                reduce { it.copy(renaming = intent.path, nameError = null) }
            }

            is ChartsIntent.OnRenameNamed -> {
                rename(name = intent.name)
            }

            ChartsIntent.OnRenameDismiss -> {
                reduce { it.copy(renaming = null, nameError = null) }
            }

            is ChartsIntent.OnDuplicate -> {
                duplicate(intent = intent)
            }

            is ChartsIntent.OnReveal -> {
                emit(effect = ChartsEffect.Reveal(path = intent.path))
            }

            is ChartsIntent.OnDeleteRequest -> {
                askDelete(path = intent.path)
            }

            ChartsIntent.OnDeleteConfirm -> {
                delete()
            }

            ChartsIntent.OnDeleteDismiss -> {
                reduce { it.copy(deleting = null) }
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
        reread()
    }

    // A chart open with no change waiting to be saved shows its file as it is now, its undo starting over: drawn
    // again by the chat or another app, the old drawing in the editor would be saved over it at the next edit.
    private fun reread() {
        state
            .value
            .open
            .keys
            .filter {
                it !in dirty
            }
            .forEach { path ->
                launchLogged(message = OPEN_FAILED) {
                    val chart = read(path = path) ?: return@launchLogged
                    val isKept = path in dirty || chart == state.value.open[path]
                    if (isKept) return@launchLogged
                    histories.remove(key = path)
                    reduce { it.copy(open = it.open + (path to chart)) }
                }
            }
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

    // One reading at a time: an older one, ended last, would leave the list as it was.
    private fun list() {
        val paths = state.value.paths
        listing?.cancel()

        listing = launchLogged(message = LIST_FAILED) {
            val listed = mutableMapOf<RelativePath, Chart>()
            val unreadable = mutableSetOf<RelativePath>()

            for (path in paths) {
                val chart = read(path = path)
                if (chart == null) unreadable += path else listed[path] = chart
            }

            val usedBy = usersOf(targets = paths.toSet())

            reduce {
                it.copy(
                    listed = listed,
                    unreadable = unreadable,
                    isLoading = false,
                    usedBy = usedBy
                )
            }
        }
    }

    private suspend fun usersOf(targets: Set<RelativePath>) = findLinkers(
        vaultPath = vaultPath,
        notes = notes,
        attachments = attachments,
        targets = targets
    )

    // The notes are read again when asked: one may have been changed since the list showed.
    private fun askDelete(path: RelativePath) {
        launchLogged(message = DELETE_FAILED) {
            val usedBy = usersOf(targets = setOf(path))[path].orEmpty()
            val deletion = ChartDeletion(path = path, usedBy = usedBy)
            reduce { it.copy(deleting = deletion) }
        }
    }

    // The vault's tree moves it to the trash, as it does any file, and drops its bookmark.
    private fun delete() {
        val path = state.value.deleting?.path ?: return
        reduce { it.copy(deleting = null) }
        emit(effect = ChartsEffect.MoveToTrash(path = path))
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

    // A name already taken is said, not changed: the person chose it.
    private fun create(name: String) {
        launchLogged(message = CREATE_FAILED) {
            val trimmed = name.trim()
            val path = RelativePath.ROOT.child(name = trimmed + ChartFile.EXTENSION)

            val refused = refusalOf(name = trimmed, path = path) ?: run {
                val created = files.createFile(vaultPath = vaultPath, path = path)
                (created as? Outcome.Failure)?.error
            }

            if (refused != null) return@launchLogged reduce { it.copy(nameError = refused) }
            store.write(vaultPath = vaultPath, path = path, content = ChartFile.EMPTY)

            reduce { current ->
                current.copy(
                    paths = current.paths + path,
                    open = current.open + (path to Chart.EMPTY),
                    isNaming = false,
                    nameError = null
                )
            }

            emit(effect = ChartsEffect.OpenChart(path = path))
        }
    }

    private suspend fun refusalOf(name: String, path: RelativePath): NotesError? = when {
        !validateFileName(name = name) -> NotesError.InvalidName
        files.exists(vaultPath = vaultPath, path = path) -> NotesError.NameTaken(name = name)
        else -> null
    }

    // Checked here, so the tree's rename, which has no field on screen for it, only meets the disk's own refusals.
    private fun rename(name: String) {
        val path = state.value.renaming ?: return

        launchLogged(message = RENAME_FAILED) {
            val trimmed = name.trim()
            val fileName = trimmed + ChartFile.EXTENSION
            val target = (path.parent ?: RelativePath.ROOT).child(name = fileName)
            val isSame = target == path

            // Only its letters' case changed: the disk of macOS and Windows finds the chart itself under the name.
            val isOwnName = target.value.equals(other = path.value, ignoreCase = true)
            val refused = if (isOwnName) null else refusalOf(name = trimmed, path = target)
            if (refused != null) return@launchLogged reduce { it.copy(nameError = refused) }
            reduce { it.copy(renaming = null, nameError = null) }
            if (isSame) return@launchLogged
            saveNow(path = path)
            emit(effect = ChartsEffect.Rename(path = path, name = fileName))
        }
    }

    // Saved before the tree renames it: a change still waiting was written to the old path, gone by then, and lost
    // (code review of 2026-12-11).
    private suspend fun saveNow(path: RelativePath) {
        val chart = state.value.open[path] ?: return
        if (!dirty.remove(element = path)) return
        saves.remove(key = path)?.cancel()
        write(path = path, chart = chart)
    }

    // The copy is named as the tree names one ("Orders copy", then "Orders copy 1"), beside the chart. An open chart
    // is copied as it shows: read from its file, the copy lacked the change not saved yet (code review of 2026-12-11).
    private fun duplicate(intent: ChartsIntent.OnDuplicate) {
        launchLogged(message = CREATE_FAILED) {
            val open = state.value.open[intent.path]
            val chart = open ?: read(path = intent.path) ?: return@launchLogged
            val name = intent.path.chartName + " " + intent.suffix

            val created = createUnderFreeName(
                noteFileOperations = files,
                vaultPath = vaultPath,
                folder = intent.path.parent ?: RelativePath.ROOT,
                baseName = name,
                extension = ChartFile.EXTENSION
            ) { files.createFile(vaultPath = vaultPath, path = it) }

            val copy = (created as? Outcome.Success)?.value ?: return@launchLogged

            store.write(
                vaultPath = vaultPath,
                path = copy,
                content = codec.write(chart = chart)
            )
        }
    }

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

        // Waiting to be saved until written ([reread]), unless edited again meanwhile.
        write(path = path, chart = latest)
        if (state.value.open[path] === latest) dirty.remove(element = path)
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
        private const val DELETE_FAILED = "A chart could not be deleted"
        private const val RENAME_FAILED = "A chart could not be renamed"
    }
}
