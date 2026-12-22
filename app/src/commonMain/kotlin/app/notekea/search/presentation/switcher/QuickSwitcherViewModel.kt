package app.notekea.search.presentation.switcher

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.BaseViewModel
import app.notekea.search.domain.SearchNoteContentUseCase
import app.notekea.search.domain.SearchNotesUseCase
import app.notekea.search.domain.SearchPassagesUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/**
 * Quick switcher palette for the vault at [vaultPath]: names and aliases are found at once; content waits for a short
 * pause in typing, the exact words showing first and the hybrid search reordering them when it answers. Every new
 * search cancels the one before; `Enter` opens a result of the text typed. The notes come from the vault tree.
 */
class QuickSwitcherViewModel(
    private val vaultPath: String,
    private val searchNotes: SearchNotesUseCase,
    private val searchNoteContent: SearchNoteContentUseCase,
    private val searchPassages: SearchPassagesUseCase,
    private val dispatchers: AppDispatchers
) : BaseViewModel<QuickSwitcherState, QuickSwitcherIntent, QuickSwitcherEffect>(
        QuickSwitcherState()
    ) {
    private var notes: Collection<NoteEntry> = emptyList()
    private var searchJob: Job? = null
    private var confirmJob: Job? = null

    override fun handleIntent(intent: QuickSwitcherIntent) {
        when (intent) {
            QuickSwitcherIntent.OnClose -> {
                dismiss()
            }

            QuickSwitcherIntent.OnConfirm -> {
                confirm()
            }

            QuickSwitcherIntent.OnModeSwitch -> {
                switchMode()
            }

            is QuickSwitcherIntent.OnIndexChange -> {
                reduce { it.copy(isIndexReady = intent.isReady) }
            }

            is QuickSwitcherIntent.OnNotesChange -> {
                changeNotes(intent.notes)
            }

            is QuickSwitcherIntent.OnOpen -> {
                openPalette(intent)
            }

            is QuickSwitcherIntent.OnQueryChange -> {
                changeQuery(intent.query)
            }

            is QuickSwitcherIntent.OnRowClick -> {
                clickRow(intent.path)
            }

            QuickSwitcherIntent.OnSelectNext -> {
                reduce { reduceSelectionMove(it, 1) }
            }

            QuickSwitcherIntent.OnSelectPrevious -> {
                reduce {
                    reduceSelectionMove(
                        it,
                        -1
                    )
                }
            }
        }
    }

    private fun openPalette(intent: QuickSwitcherIntent.OnOpen) {
        reduce {
            reduceOpened(
                it,
                intent.mode,
                intent.query,
                intent.purpose
            )
        }

        search(false)
    }

    private fun dismiss() {
        close()
        emit(QuickSwitcherEffect.Dismissed)
    }

    private fun close() {
        searchJob?.cancel()
        confirmJob?.cancel()
        reduce { QuickSwitcherState(isIndexReady = it.isIndexReady) }
    }

    // Text typed at once and Enter right after (a fast typist, a paste) wait for the search of that text.
    private fun confirm() {
        confirmJob?.cancel()

        confirmJob = launchGuarded(::showUnexpectedError) {
            val answered = state.first { it.isAnswered }
            val row = answered.rows.getOrNull(answered.selectedIndex)
            row?.let { open(it) }
        }
    }

    private fun clickRow(path: RelativePath) {
        state
            .value
            .rows
            .firstOrNull { it.path == path }
            ?.let { open(it) }
    }

    private fun open(row: QuickSwitcherRow) {
        val purpose = state.value.purpose
        close()

        val effect = when (purpose) {
            QuickSwitcherPurpose.OPEN -> {
                QuickSwitcherEffect.OpenNote(row.path, row.passage)
            }

            QuickSwitcherPurpose.LINK -> {
                QuickSwitcherEffect.LinkNote(row.path)
            }
        }

        emit(effect)
    }

    private fun changeQuery(query: String) {
        if (query == state.value.query) return
        reduce { it.copy(query = query, isAnswered = false, selectedIndex = 0) }
        search(true)
    }

    private fun switchMode() {
        // Linking picks a note by name: there is no content search to switch to.
        if (state.value.purpose == QuickSwitcherPurpose.LINK) return

        val next = if (state.value.mode == QuickSwitcherMode.NOTES) {
            QuickSwitcherMode.CONTENT
        } else {
            QuickSwitcherMode.NOTES
        }

        reduce { it.copy(mode = next, isAnswered = false, selectedIndex = 0) }

        search(false)
    }

    private fun changeNotes(notes: Collection<NoteEntry>) {
        this.notes = notes
        if (state.value.isOpen) search(false)
    }

    /** Runs the search for the current text and mode, replacing any search still running. */
    private fun search(debounce: Boolean) {
        searchJob?.cancel()

        val (mode, query) = state.value.let {
            it.mode to it.query
        }

        val notes = notes

        searchJob = launchGuarded(::showUnexpectedError) {
            when (mode) {
                QuickSwitcherMode.NOTES -> {
                    val rows = withContext(dispatchers.default) {
                        searchNotes(notes = notes, query = query).map(::noteRowOf)
                    }

                    reduce {
                        it.copy(
                            rows = rows,
                            isAnswered = true,
                            selectedIndex = 0,
                            isSearching = false
                        )
                    }
                }

                QuickSwitcherMode.CONTENT -> {
                    searchContent(notes, query, debounce)
                }
            }
        }
    }

    /** The exact words at once, then the same results by meaning and keywords, which keep the row selected. */
    private suspend fun searchContent(
        notes: Collection<NoteEntry>,
        query: String,
        debounce: Boolean
    ) {
        reduce { it.copy(isSearching = query.isNotBlank()) }

        if (debounce) delay(CONTENT_DEBOUNCE)

        val exact = searchNoteContent(vaultPath = vaultPath, notes = notes, query = query)
            .map(::contentRowOf)

        reduce { it.copy(rows = exact, isAnswered = true, selectedIndex = 0) }

        val passages = searchPassages(vaultPath, notes, query)

        reduce { reduceHybridAnswer(it, exact, passages) }
    }

    private fun showUnexpectedError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(isSearching = false, hasUnexpectedError = true) }
    }

    companion object {
        /** Content search waits for this pause in typing, so it does not run for every keystroke. */
        private val CONTENT_DEBOUNCE = 150.milliseconds
        private const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error in the quick switcher"
    }
}
