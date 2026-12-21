package app.notekea.query.presentation.viewmodel

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.llm.domain.ModelReadinessSource
import app.notekea.core.notes.domain.CreateNoteUseCase
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import app.notekea.core.presentation.BaseViewModel
import app.notekea.query.domain.BuildBoardUseCase
import app.notekea.query.domain.BuildQueryCatalogUseCase
import app.notekea.query.domain.QueryPreferencesStore
import app.notekea.query.domain.QueryResult
import app.notekea.query.domain.QuerySave
import app.notekea.query.domain.QueryTranslation
import app.notekea.query.domain.RunQueryUseCase
import app.notekea.query.domain.SaveQueryUseCase
import app.notekea.query.domain.TranslateQueryUseCase
import app.notekea.query.domain.VaultQuery
import app.notekea.query.presentation.model.QueryEffect
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.model.QueryNotice
import app.notekea.query.presentation.model.QueryState
import app.notekea.query.presentation.model.QueryView
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/**
 * The Kanban tab for the vault at [vaultPath], and the writes of its notes' query blocks. The query, kept between runs,
 * runs off the UI thread on each change, never while the tab is closed; [QueryState.notesVersion] reruns the blocks.
 * The board groups what was found ([buildBoard]); a card moved sets its note's value, a new one starts in its column.
 */
class QueryViewModel(
    private val vaultPath: String,
    private val runQuery: RunQueryUseCase,
    private val buildCatalog: BuildQueryCatalogUseCase,
    private val setProperty: SetPropertyUseCase,
    private val saveQuery: SaveQueryUseCase,
    private val preferencesStore: QueryPreferencesStore,
    private val translateQuery: TranslateQueryUseCase,
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
    private val propertyPreferences: PropertyPreferencesStore,
    private val createNote: CreateNoteUseCase,
    modelReadiness: ModelReadinessSource,
    private val buildBoard: BuildBoardUseCase = BuildBoardUseCase()
) : BaseViewModel<QueryState, QueryIntent, QueryEffect>(initialState = QueryState()) {
    private var notes: Collection<NoteEntry> = emptyList()
    private var isShown = false
    private var isQueryRead = false
    private var refreshJob: Job? = null
    private var describeJob: Job? = null
    private val queryWrites = Mutex()
    private val noteSaves = Mutex()

    init {
        launchLogged(message = UNEXPECTED_ERROR) {
            val query = preferencesStore.read(vaultPath = vaultPath)
            isQueryRead = true
            reduce { it.copy(query = query) }
            refresh()
        }

        launchLogged(message = UNEXPECTED_ERROR) {
            propertyPreferences.observe().collect { chosen ->
                reduce { it.copy(statuses = chosen.statuses) }
                refresh()
            }
        }

        launchLogged(message = UNEXPECTED_ERROR) {
            modelReadiness.observe().collect { model ->
                reduce { it.copy(model = model) }
            }
        }
    }

    override fun handleIntent(intent: QueryIntent) {
        when (intent) {
            is QueryIntent.OnNotesChange -> {
                setNotes(changed = intent.notes)
            }

            is QueryIntent.OnShownChange -> {
                isShown = intent.isShown
                refresh()
            }

            is QueryIntent.OnNoteOpen -> {
                emit(effect = QueryEffect.OpenNote(path = intent.path))
            }

            is QueryIntent.OnCellChange -> {
                write(path = intent.path, property = intent.property)
            }

            is QueryIntent.OnSave -> {
                save(path = intent.path)
            }

            QueryIntent.OnNoticeDismiss -> {
                reduce { it.copy(notice = null) }
            }

            is QueryIntent.OnDescribe -> {
                describe(request = intent.request)
            }

            QueryIntent.OnDescribeStop -> {
                describeJob?.cancel()
                reduce { it.copy(isDescribing = false) }
            }

            QueryIntent.OnModelSettingsOpen -> {
                emit(effect = QueryEffect.OpenModelSettings)
            }

            is QueryIntent.OnViewChange -> {
                reduce { it.copy(view = intent.view) }
            }

            is QueryIntent.OnGroupChange -> {
                reduce { it.copy(groupBy = intent.property) }
                refresh()
            }

            is QueryIntent.OnCardMove -> {
                val value = PropertyValue.Text(text = intent.value)

                write(
                    path = intent.path,
                    property = NoteProperty(key = state.value.groupBy, value = value)
                )
            }

            is QueryIntent.OnCardAdd -> {
                addCard(value = intent.value, name = intent.name)
            }

            else -> {
                onQueryChange(intent = intent)
            }
        }
    }

    /** The intents of the query's own controls. */
    private fun onQueryChange(intent: QueryIntent) {
        when (intent) {
            is QueryIntent.OnFilterAdd -> {
                change(isFiltering = true) { it.copy(filters = it.filters + intent.filter) }
            }

            is QueryIntent.OnFilterChange -> {
                change(isFiltering = true) { query ->
                    query.copy(
                        filters = query.filters.mapIndexed { i, old ->
                            if (i == intent.index) {
                                intent.filter
                            } else {
                                old
                            }
                        }
                    )
                }
            }

            is QueryIntent.OnFilterRemove -> {
                change(isFiltering = true) { query ->
                    query.copy(
                        filters = query.filters.filterIndexed { i, _ -> i != intent.index }
                    )
                }
            }

            is QueryIntent.OnSortChange -> {
                change { it.copy(sort = intent.sort) }
            }

            is QueryIntent.OnColumnToggle -> {
                change { toggled(query = it, column = intent.column) }
            }

            else -> {}
        }
    }

    /** Turns [request] into the query's controls; nothing changes when it cannot, and the notice says why. */
    private fun describe(request: String) {
        val isIgnored =
            request.isBlank() ||
                state.value.isDescribing ||
                !state.value.model.canAsk

        if (isIgnored) return

        reduce { it.copy(isDescribing = true, notice = null) }

        // Any failure ends the filling with a notice: it stayed on "Filling the rules…" for good.
        describeJob = launchGuarded(onError = ::describeFailed) {
            val iso = CalendarDate.today(localCalendar = localCalendar, clock = clock).iso
            val catalog = withContext(context = dispatchers.default) { buildCatalog(notes) }
            val translated = translateQuery(request = request, catalog = catalog, today = iso)

            if (translated is QueryTranslation.Query) {
                change(isFiltering = true) { translated.query.copy(columns = it.columns) }
            }

            reduce { it.copy(isDescribing = false, notice = noticeOf(translated = translated)) }
        }
    }

    private fun describeFailed(throwable: Throwable) {
        logger.e(throwable = throwable) { UNEXPECTED_ERROR }
        reduce { it.copy(isDescribing = false, notice = QueryNotice.NotUnderstood) }
    }

    private fun noticeOf(translated: QueryTranslation): QueryNotice? = when (translated) {
        is QueryTranslation.Query -> {
            null
        }

        is QueryTranslation.UnknownProperty -> {
            QueryNotice.UnknownProperty(translated.property, translated.suggestions)
        }

        is QueryTranslation.UnknownFolder -> {
            QueryNotice.UnknownFolder(translated.folder, translated.suggestions)
        }

        QueryTranslation.NoModel -> {
            QueryNotice.NoModel
        }

        QueryTranslation.Failed -> {
            QueryNotice.NotUnderstood
        }
    }

    /** The columns with [column] shown or hidden; choosing the first keeps the ones the table shows until now. */
    private fun toggled(query: VaultQuery, column: String): VaultQuery {
        val shown = query.columns ?: state.value.result.columns
        return query.copy(columns = if (column in shown) shown - column else shown + column)
    }

    /** What [query], a block's, finds in the vault as this view model knows it. */
    suspend fun resultOf(query: VaultQuery): QueryResult {
        val shown = notes
        return withContext(context = dispatchers.default) { runQuery(query, shown) }
    }

    private fun setNotes(changed: Collection<NoteEntry>) {
        notes = changed
        reduce { it.copy(notesVersion = it.notesVersion + 1) }
        refresh()
    }

    // Filtering or describing shows the table: what was found, property by property.
    private fun change(isFiltering: Boolean = false, update: (VaultQuery) -> VaultQuery) {
        reduce {
            val view = if (isFiltering) QueryView.TABLE else it.view
            it.copy(query = update(it.query), notice = null, view = view)
        }

        launchLogged(message = UNEXPECTED_ERROR) {
            // The latest query, in turn: of two quick changes, the first must not be the one that stays.
            queryWrites.withLock {
                preferencesStore.write(vaultPath = vaultPath, query = state.value.query)
            }
        }

        refresh()
    }

    private fun refresh() {
        if (!isShown || !isQueryRead) return
        val query = state.value.query
        val shown = notes
        refreshJob?.cancel()

        val (groupBy, statuses) = state.value.let {
            it.groupBy to it.statuses
        }

        refreshJob = launchLogged(message = UNEXPECTED_ERROR) {
            val (result, catalog) = withContext(context = dispatchers.default) {
                withEveryProperty(
                    result = runQuery(query, shown),
                    query = query,
                    notes = shown
                ) to buildCatalog(shown)
            }

            val board = withContext(context = dispatchers.default) {
                buildBoard(
                    rows = result.rows,
                    notes = shown,
                    groupBy = groupBy,
                    statuses = statuses
                )
            }

            reduce { it.copy(result = result, catalog = catalog, board = board, isLoading = false) }
        }
    }

    // The tab's table, until its columns are chosen, shows every property the notes found have, as their cards do.
    private fun withEveryProperty(
        result: QueryResult,
        query: VaultQuery,
        notes: Collection<NoteEntry>
    ): QueryResult {
        if (query.columns != null) return result
        val found = result.rows.map { it.path }.toSet()

        val keys = buildCatalog(
            notes.filter {
                it.file.path in found
            }
        ).keys.map { it.name }

        return runQuery(query.copy(columns = (query.properties + keys).distinct()), notes)
    }

    // A cell changes its note, whose row shows the new value at once.
    private fun write(path: RelativePath, property: NoteProperty) {
        launchGuarded(onError = ::showFailure) {
            val rewrite = setProperty(vaultPath = vaultPath, path = path, property = property)

            if (finishWrite(rewrite = rewrite)) {
                setNotes(
                    changed = notes.map {
                        if (it.file.path == path) withProperty(it, property) else it
                    }
                )
            }
        }
    }

    // A new note at the vault's top, with the column's value unless it is the column of notes without one, opened.
    private fun addCard(value: String, name: String) {
        val groupBy = state.value.groupBy

        launchGuarded(onError = ::showFailure) {
            val created = createNote(
                vaultPath = vaultPath,
                folder = RelativePath.ROOT,
                baseName = name
            )

            val path = (created as? Outcome.Success)?.value

            if (path == null) {
                reduce { it.copy(notice = QueryNotice.WriteFailed) }
                return@launchGuarded
            }

            val property = NoteProperty(
                key = groupBy,
                value = PropertyValue.Text(text = value)
            )

            // Opened all the same: the note exists, and a failed write says so (finishWrite's notice).
            finishWrite(
                rewrite = setProperty(vaultPath = vaultPath, path = path, property = property)
            )

            emit(effect = QueryEffect.OpenNote(path = path))
        }
    }

    private fun save(path: RelativePath) {
        val query = state.value.query

        launchGuarded(onError = ::showFailure) {
            // In turn: the second of two quick clicks must find the first one's block.
            val saved = noteSaves.withLock {
                saveQuery(vaultPath = vaultPath, path = path, query = query)
            }

            when (saved) {
                is QuerySave.Written -> {
                    finishWrite(rewrite = saved.rewrite)
                    reduce { it.copy(notice = QueryNotice.Saved(path = path)) }
                }

                QuerySave.AlreadyThere -> {
                    reduce { it.copy(notice = QueryNotice.AlreadySaved(path = path)) }
                }

                QuerySave.Failed -> {
                    finishWrite(rewrite = null)
                }
            }
        }
    }

    /** Tells the editors of the note written, or the person that none was; whether it was. */
    private fun finishWrite(rewrite: NoteRewrite?): Boolean {
        if (rewrite == null) {
            reduce { it.copy(notice = QueryNotice.WriteFailed) }
            return false
        }

        emit(
            effect = QueryEffect.NoteRewritten(path = rewrite.path, original = rewrite.original)
        )

        return true
    }

    private fun withProperty(entry: NoteEntry, property: NoteProperty): NoteEntry {
        val properties = entry.metadata.properties

        val written = properties.firstOrNull {
            it.key.equals(other = property.key, ignoreCase = true)
        }

        val changed = if (written != null) {
            properties.map {
                if (it === written) property.copy(key = written.key) else it
            }
        } else {
            properties + property
        }

        return entry.copy(metadata = entry.metadata.copy(properties = changed))
    }

    private fun showFailure(throwable: Throwable) {
        logger.e(throwable = throwable) { UNEXPECTED_ERROR }
        reduce { it.copy(notice = QueryNotice.WriteFailed) }
    }

    private companion object {
        const val UNEXPECTED_ERROR = "Unexpected query failure"
    }
}
