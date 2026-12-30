package app.notekea.feature.editor.presentation.find

import androidx.compose.ui.text.TextRange
import app.notekea.feature.editor.domain.editing.CarriedEdit
import app.notekea.feature.editor.presentation.viewmodel.EditorHost

internal class EditorFind(private val host: EditorHost) {
    private val noteSearch = NoteSearch()

    private var searchedBody = ""

    fun search(query: String) {
        updateMatches(
            query,
            host.buffer.text.toString(),
            false
        )

        selectCurrentMatch()
    }

    fun updateMatches(query: String, body: String, keepCurrent: Boolean) {
        val matches = noteSearch.matches(body, query)
        val before = searchedBody
        searchedBody = body

        host.reduce { state ->
            val kept = state.find?.takeIf { keepCurrent }

            val previous = kept?.let {
                currentAfterEdit(it, before, body, matches)
            }

            val current = if (matches.isEmpty()) {
                null
            } else {
                (previous ?: 0).coerceAtMost(matches.lastIndex)
            }

            state.copy(find = FindState(query, matches, current))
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

    private fun currentAfterEdit(
        find: FindState,
        before: String,
        after: String,
        matches: List<IntRange>
    ): Int? {
        val match = find.current?.let { find.matches.getOrNull(it) } ?: return null
        // Kept by index, the current match would become an earlier one when text is typed above it.
        val start = CarriedEdit.offsetAfter(match.first, before, after)
        val next = matches.indexOfFirst { it.first >= start }
        return if (next >= 0) next else matches.lastIndex
    }

    private fun selectCurrentMatch() {
        val find = host.state.value.find ?: return

        val match = find.current?.let { find.matches.getOrNull(it) } ?: return

        host.buffer.edit {
            selection = TextRange(match.first, match.last + 1)
        }
    }
}
