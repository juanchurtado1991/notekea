package app.notekea.search.presentation.switcher

import app.notekea.core.presentation.designsystem.components.menus.paletteSelectionKept
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.search.domain.ContentSearchResult
import app.notekea.search.domain.NoteMatchField
import app.notekea.search.domain.NoteSearchResult
import app.notekea.search.domain.PassageResult
import app.notekea.search.domain.SearchNoteContentUseCase

// Pure state transitions of the quick switcher, unit tested directly (`ARCHITECTURE.md` §4).

internal fun reduceOpened(
    state: QuickSwitcherState,
    mode: QuickSwitcherMode,
    query: String,
    purpose: QuickSwitcherPurpose
): QuickSwitcherState = state.copy(
    true,
    mode,
    query,
    isAnswered = false,
    selectedIndex = 0,
    purpose = purpose
)

internal fun noteRowOf(result: NoteSearchResult): QuickSwitcherRow {
    val path = result.note.file.path
    val isName = result.field == NoteMatchField.NAME
    val hasDetail = result.field == NoteMatchField.ALIAS || result.field == NoteMatchField.PATH

    val detailRanges = if (hasDetail) result.ranges else emptyList()

    val nameRanges = if (isName) result.ranges else emptyList()

    return QuickSwitcherRow(
        path,
        path.nameWithoutExtension,
        nameRanges,
        detailRanges,
        folderOf(path),
        result.text.takeIf { hasDetail }
    )
}

internal fun contentRowOf(result: ContentSearchResult): QuickSwitcherRow {
    val path = result.note.file.path

    return QuickSwitcherRow(
        path,
        path.nameWithoutExtension,
        detailRanges = result.ranges,
        folder = folderOf(path),
        detail = result.snippet,
        passage = result.line
    )
}

internal fun passageRowOf(result: PassageResult): QuickSwitcherRow {
    val path = result.note.file.path

    return QuickSwitcherRow(
        path,
        path.nameWithoutExtension,
        detailRanges = result.ranges,
        folder = listOfNotNull(folderOf(path), result.heading)
            .joinToString(separator = PLACE_SEPARATOR)
            .ifEmpty { null },
        detail = result.snippet,
        passage = result.range
    )
}

/**
 * The hybrid search answered: its passages come first, then the notes only the exact words found, keeping the selected
 * row. A note with every searched word always stays. A search that could not run keeps the exact words and says so.
 */
internal fun reduceHybridAnswer(
    state: QuickSwitcherState,
    exact: List<QuickSwitcherRow>,
    outcome: Outcome<List<PassageResult>, IndexRunError>
): QuickSwitcherState {
    val passages = outcome.valueOrNull().orEmpty().map(::passageRowOf)

    val found = passages.mapTo(HashSet()) { it.path }
    val exactPaths = exact.mapTo(HashSet()) { it.path }
    val roomForMeaning = SearchNoteContentUseCase.DEFAULT_LIMIT - exact.size
    var meaning = 0

    val kept = passages.filter {
        it.path in exactPaths || meaning++ < roomForMeaning
    }

    val rows = kept + exact.filter {
        it.path !in found
    }

    // Its exact words are shown by now: the row selected among them stays selected.
    return reduceRows(state.copy(isAnswered = true), rows).copy(
        isSearching = false,
        isMeaningOff = outcome is Outcome.Failure
    )
}

/** The [rows] that answer the question; asked again (the notes changed), the row selected stays selected. */
internal fun reduceRows(state: QuickSwitcherState, rows: List<QuickSwitcherRow>): QuickSwitcherState {
    val selected = state.rows.getOrNull(state.selectedIndex).takeIf { state.isAnswered }

    return state.copy(
        rows = rows,
        isAnswered = true,
        selectedIndex = paletteSelectionKept(rows, { row, kept -> row.path == kept.path }, selected)
    )
}

private const val PLACE_SEPARATOR = " › "

private fun folderOf(path: RelativePath): String? = path.parent?.takeUnless { it.isRoot }?.value
