package app.notekea.feature.search.presentation.switcher

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.components.menus.paletteSelectionKept
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.feature.search.domain.ContentSearchResult
import app.notekea.feature.search.domain.NoteMatchField
import app.notekea.feature.search.domain.NoteSearchResult
import app.notekea.feature.search.domain.PassageResult
import app.notekea.feature.search.domain.SearchNoteContentUseCase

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

    return reduceRows(state.copy(isAnswered = true), rows).copy(
        isSearching = false,
        isMeaningOff = outcome is Outcome.Failure
    )
}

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
