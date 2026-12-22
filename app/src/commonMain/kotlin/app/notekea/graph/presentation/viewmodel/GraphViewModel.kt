package app.notekea.graph.presentation.viewmodel

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.domain.FuzzyMatcher
import app.notekea.core.notes.domain.MarkdownLineStripper
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.ViewModelHost
import app.notekea.graph.domain.BuildNoteGraphUseCase
import app.notekea.graph.domain.GraphLayout
import app.notekea.graph.domain.GraphPreferences
import app.notekea.graph.domain.GraphPreferencesStore
import app.notekea.graph.domain.LinkNotesUseCase
import app.notekea.graph.domain.NoteGraph
import app.notekea.graph.presentation.model.GraphDirection
import app.notekea.graph.presentation.model.GraphDot
import app.notekea.graph.presentation.model.GraphEffect
import app.notekea.graph.presentation.model.GraphIntent
import app.notekea.graph.presentation.model.GraphLine
import app.notekea.graph.presentation.model.GraphScope
import app.notekea.graph.presentation.model.GraphState
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * The graph tab for the vault at [vaultPath]. It opens on the note it was opened from and its neighbors, on rings; with
 * no note it asks for one. Choosing a note around another moves it to the center. Every change replaces the work under
 * way, the layout runs off the UI thread, and nothing runs while its tab is closed.
 */
class GraphViewModel(
    private val vaultPath: String,
    private val buildNoteGraph: BuildNoteGraphUseCase,
    findRelatedNotes: FindRelatedNotesUseCase,
    private val linkNotes: LinkNotesUseCase,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase,
    private val fuzzyMatcher: FuzzyMatcher,
    noteTextCache: NoteTextCache,
    markdownLineStripper: MarkdownLineStripper,
    private val preferencesStore: GraphPreferencesStore,
    private val dispatchers: AppDispatchers
) : BaseViewModel<GraphState, GraphIntent, GraphEffect>(GraphState()) {
    private val layout = GraphLayout()
    private var notes: Map<RelativePath, NoteEntry> = emptyMap()
    private var graph: NoteGraph? = null

    private val host = object :
        GraphHost,
        ViewModelHost<GraphState, GraphEffect> by hostOf(::logUnexpectedError) {
        override val notes: Map<RelativePath, NoteEntry> get() = this@GraphViewModel.notes

        override var graph: NoteGraph?
            get() = this@GraphViewModel.graph
            set(value) {
                this@GraphViewModel.graph = value
            }

        override fun change(transform: (GraphState) -> GraphState) = this@GraphViewModel.change(transform)
    }

    private val search = GraphSearch(fuzzyMatcher, host)

    private val linking = GraphLinking(
        vaultPath,
        linkNotes,
        applyLinkUpdates,
        host
    )
    private var openedFrom: RelativePath? = null

    // The center the notes no longer hold, until a rename tells where it went or another note is chosen.
    private var lostCenter: RelativePath? = null
    private val relatedNotes = GraphRelatedNotes(vaultPath, findRelatedNotes, noteTextCache)
    private val previews = GraphPreviews(vaultPath, noteTextCache, markdownLineStripper)
    private var isShown = false
    private var refreshJob: Job? = null
    private var previewJob: Job? = null

    init {
        launchGuarded(::logUnexpectedError) {
            val preferences = preferencesStore.read(vaultPath)
            reduce { it.copy(excludedFolders = preferences.excludedFolders) }
            refresh()
        }
    }

    override fun handleIntent(intent: GraphIntent) {
        when (intent) {
            is GraphIntent.OnNotesChange -> {
                changeNotes(intent.notes)
            }

            is GraphIntent.OnRenamed -> {
                rename(intent.from, intent.to)
            }

            is GraphIntent.OnIndexChange -> {
                changeIndex(intent.isReady)
            }

            is GraphIntent.OnShownChange -> {
                changeShown(intent.isShown)
            }

            is GraphIntent.OnOpen -> {
                open(intent.note)
            }

            is GraphIntent.OnScopeSelect -> {
                selectScope(intent.scope)
            }

            is GraphIntent.OnDepthSelect -> {
                change { it.copy(depth = intent.depth) }
            }

            is GraphIntent.OnNoteSelect -> {
                select(intent.path)
            }

            is GraphIntent.OnMove -> {
                move(intent.direction)
            }

            GraphIntent.OnOpenSelected -> {
                state.value.selected?.let { emit(GraphEffect.OpenNote(it)) }
            }

            is GraphIntent.OnNoteOpen -> {
                emit(GraphEffect.OpenNote(intent.path))
            }

            GraphIntent.OnBack -> {
                openedFrom?.let { emit(GraphEffect.OpenNote(it)) }
            }

            GraphIntent.OnInspectorToggle -> {
                reduce { it.copy(isInspectorOpen = !it.isInspectorOpen) }
            }

            GraphIntent.OnRelatedToggle -> {
                change { it.copy(showsRelated = !it.showsRelated) }
            }

            GraphIntent.OnOrphansToggle -> {
                change { it.copy(showsOrphans = !it.showsOrphans) }
            }

            is GraphIntent.OnFolderToggle -> {
                toggleFolder(intent.folder)
            }

            GraphIntent.OnSearchOpen -> {
                reduce { it.copy(isSearching = true) }
            }

            GraphIntent.OnSearchClose -> {
                search.close()
            }

            is GraphIntent.OnQueryChange -> {
                search.changeQuery(intent.query)
            }

            is GraphIntent.OnMatchStep -> {
                search.step(intent.isForward)
            }

            is GraphIntent.OnLink -> {
                linking.link(intent.path)
            }

            GraphIntent.OnLinkUndo -> {
                linking.undo()
            }
        }
    }

    private fun changeNotes(notes: Collection<NoteEntry>) {
        this.notes = notes.associateBy { it.file.path }
        graph = null
        relatedNotes.forget()
        refresh()
    }

    private fun rename(from: RelativePath, to: RelativePath) {
        val lost = lostCenter
        lostCenter = null
        openedFrom = openedFrom?.rebased(from, to)

        change {
            it.copy(
                center = (it.center ?: lost)?.rebased(from, to),
                selected = it.selected?.rebased(from, to)
            )
        }
    }

    private fun changeIndex(isReady: Boolean) {
        if (isReady == state.value.isIndexReady) return
        relatedNotes.forget()
        change { it.copy(isIndexReady = isReady) }
    }

    private fun changeShown(isShown: Boolean) {
        this.isShown = isShown
        refresh()
    }

    private fun open(note: RelativePath?) {
        openedFrom = note
        lostCenter = null
        change { it.copy(center = note, selected = note, scope = GraphScope.THIS_NOTE) }
    }

    private fun selectScope(scope: GraphScope) {
        change {
            it.copy(
                scope = scope,
                center = it.selected ?: it.center
            )
        }
    }

    private fun select(path: RelativePath) {
        reduce { it.copy(linked = null, linkFailed = false) }

        if (state.value.scope == GraphScope.THIS_NOTE) {
            change { it.copy(center = path, selected = path) }
        } else {
            reduce { it.copy(selected = path) }
            showPreviewNow()
        }
    }

    private fun move(direction: GraphDirection) {
        val current = state.value
        val selected = current.selected ?: return
        noteTowards(direction, selected, current.dots, current.lines)?.let { select(it) }
    }

    private fun toggleFolder(folder: String) {
        change {
            val excluded = it.excludedFolders
            val isExcluded = folder in excluded
            it.copy(excludedFolders = if (isExcluded) excluded - folder else excluded + folder)
        }

        launchGuarded(::logUnexpectedError) {
            val preferences = GraphPreferences(state.value.excludedFolders)
            preferencesStore.write(vaultPath, preferences)
        }
    }

    private fun change(transform: (GraphState) -> GraphState) {
        reduce(transform)
        refresh()
    }

    /** Draws the graph for the current state again, replacing any work still running; with its tab closed, nothing. */
    private fun refresh() {
        if (!isShown) return
        previewJob?.cancel()
        refreshJob?.cancel()

        refreshJob = launchGuarded(::logUnexpectedError) {
            reduce { it.copy(graph == null) }

            val whole = graph ?: buildNoteGraph(vaultPath, notes.values).also { graph = it }

            val current = state.value

            val folders = whole
                .nodes
                .map { it.folder }
                .filter { it.isNotEmpty() }
                .distinct()
                .sorted()

            val shown = whole.withoutFolders(current.excludedFolders)

            // A center missing from the notes is kept aside: they may still be loading, or a rename that moved
            // it may come after them. Before any note comes it stays the center, so the graph opens on it then.
            val wanted = current.center ?: lostCenter

            val center = wanted?.takeIf {
                it in notes
            }

            lostCenter = wanted.takeIf { center == null }

            val keptCenter = if (notes.isEmpty()) wanted else center

            val (dots, lines) = when {
                current.scope == GraphScope.WHOLE_VAULT -> vaultOf(shown)
                center != null -> aroundOf(shown, center)
                else -> emptyList<GraphDot>() to emptyList()
            }

            reduce {
                search.withMatches(
                    it.copy(
                        false,
                        center = keptCenter,
                        dots = dots,
                        lines = lines,
                        folders = folders,
                        isTooLarge =
                            current.scope == GraphScope.WHOLE_VAULT && dots.size > MAX_VAULT_NOTES
                    )
                )
            }

            showPreview()
        }
    }

    private suspend fun vaultOf(graph: NoteGraph): Pair<List<GraphDot>, List<GraphLine>> {
        val shown = if (state.value.showsOrphans) graph else graph.withoutOrphans()

        val points = withContext(dispatchers.default) {
            layout.spread(
                shown,
                onRound = { coroutineContext.ensureActive() }
            )
        }

        return dotsOf(graph = shown, points = points, depths = emptyMap()) to linesOf(shown)
    }

    /** The notes around [center], on rings; those close in meaning go on the ring outside the last. */
    private suspend fun aroundOf(
        graph: NoteGraph,
        center: RelativePath
    ): Pair<List<GraphDot>, List<GraphLine>> {
        val depth = state.value.depth

        val depths = graph.depthsFrom(center, depth).toMutableMap()

        val known = graph.nodes.mapTo(HashSet()) { it.path }

        val isAsked = state.value.showsRelated && state.value.isIndexReady

        val related = if (isAsked) {
            relatedNotes.of(center, notes).filter {
                it in known
            }
        } else {
            emptyList()
        }

        related.forEach {
            depths.getOrPut(it) {
                depth + 1
            }
        }

        val around = graph.only(paths = depths.keys).withRelated(center, related)

        val points = withContext(dispatchers.default) {
            layout.rings(around, depths)
        }

        return dotsOf(graph = around, points = points, depths = depths) to linesOf(around)
    }

    private fun linesOf(graph: NoteGraph): List<GraphLine> = graph.edges.map {
        GraphLine(it.first, it.second, it.isRelated)
    }

    private fun showPreviewNow() {
        previewJob?.cancel()
        previewJob = launchGuarded(::logUnexpectedError) { showPreview() }
    }

    /** The selected note, or the center, in the inspector at once; what it could link to follows, from the model. */
    private suspend fun showPreview() {
        val current = state.value
        val path = current.selected ?: current.center

        val entry = path?.let {
            notes[it]
        } ?: return reduce { it.copy(preview = null) }

        val kept = current.preview
            ?.takeIf { it.path == path }
            ?.suggested
            .orEmpty()

        val preview = previews.of(entry, current.lines, kept)

        reduce {
            if ((it.selected ?: it.center) == path) it.copy(preview = preview) else it
        }

        val shown = graph?.withoutFolders(current.excludedFolders)
        if (shown == null || !current.isIndexReady) return

        val suggested = relatedNotes.notLinked(path, shown, notes)

        reduce { state ->
            state.copy(
                preview = state.preview?.let {
                    if (it.path == path) it.copy(suggested = suggested) else it
                }
            )
        }
    }

    private fun logUnexpectedError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(false) }
    }

    private companion object {
        const val MAX_VAULT_NOTES = 2_000
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error in the graph"
    }
}
