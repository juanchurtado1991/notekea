package app.notekea.editor.presentation.find

import androidx.compose.ui.text.TextRange
import app.notekea.editor.domain.CarriedEdit
import app.notekea.editor.presentation.viewmodel.EditorHost

/** Find in note: the matches of the query in the text, the current one selected in it. */
internal class EditorFind(private val host: EditorHost) {
    private val noteSearch = NoteSearch()

    // The text the matches in the state were found in, to follow the current one through the next edit.
    private var searchedBody = ""

    fun search(query: String) {
        updateMatches(
            query = query,
            body = host.buffer.text.toString(),
            keepCurrent = false
        )

        selectCurrentMatch()
    }

    /** Finds [query] again; after an edit the current match stays the same one when it still exists. */
    fun updateMatches(query: String, body: String, keepCurrent: Boolean) {
        val matches = noteSearch.matches(text = body, query = query)
        val before = searchedBody
        searchedBody = body

        host.reduce { state ->
            val kept = state.find?.takeIf { keepCurrent }

            val previous = kept?.let {
                currentAfterEdit(find = it, before = before, after = body, matches = matches)
            }

            val current = if (matches.isEmpty()) {
                null
            } else {
                (previous ?: 0).coerceAtMost(maximumValue = matches.lastIndex)
            }

            state.copy(
                find = FindState(query = query, matches = matches, current = current)
            )
        }
    }

    fun moveToMatch(step: Int) {
        host.reduce { state ->
            val find = state.find ?: return@reduce state
            val count = find.matches.size
            if (count == 0) return@reduce state
            val next = ((find.current ?: 0) + step + count) % count
            state.copy(find = find.copy(current = next))
        }

        selectCurrentMatch()
    }

    fun close() {
        selectCurrentMatch()
        host.reduce { it.copy(find = null) }
    }

    /** The match that was current in [before], found by its place in [after], which moves with the edit. */
    private fun currentAfterEdit(
        find: FindState,
        before: String,
        after: String,
        matches: List<IntRange>
    ): Int? {
        val match = find.current?.let { find.matches.getOrNull(index = it) } ?: return null
        // Code review 2026-12-11: kept by its index, the current match became an earlier one when text was typed
        // above it.
        val start = CarriedEdit.offsetAfter(offset = match.first, before = before, after = after)
        val next = matches.indexOfFirst { it.first >= start }
        return if (next >= 0) next else matches.lastIndex
    }

    /** Selects the current match in the text, so closing the bar leaves the cursor on it. */
    private fun selectCurrentMatch() {
        val find = host.state.value.find ?: return

        val match = find.current?.let { find.matches.getOrNull(index = it) } ?: return

        host.buffer.edit {
            selection = TextRange(
                start = match.first,
                end = match.last + 1
            )
        }
    }
}
