package app.notekea.feature.graph.presentation.viewmodel

import app.notekea.core.notes.domain.match.FuzzyMatcher
import app.notekea.feature.graph.presentation.model.GraphScope
import app.notekea.feature.graph.presentation.model.GraphState

internal class GraphSearch(private val fuzzyMatcher: FuzzyMatcher, private val host: GraphHost) {
    fun close() {
        host.reduce {
            it.copy(
                isSearching = false,
                query = "",
                matches = emptyList(),
                matchIndex = -1
            )
        }
    }

    fun changeQuery(query: String) {
        host.reduce {
            withMatches(it.copy(query = query, matchIndex = -1))
        }
    }

    fun withMatches(state: GraphState): GraphState {
        val paths = host
            .graph
            ?.withoutFolders(state.excludedFolders)
            ?.nodes
            ?.map { it.path }
            .orEmpty()

        val matches = matchesOf(state.query, paths, fuzzyMatcher)

        val matchIndex = state.matchIndex.coerceAtMost(matches.lastIndex)

        return state.copy(matches = matches, matchIndex = matchIndex)
    }

    fun step(isForward: Boolean) {
        val current = host.state.value
        val count = current.matches.size
        if (count == 0) return

        val index = when {
            current.matchIndex >= 0 -> {
                (current.matchIndex + if (isForward) 1 else count - 1) %
                    count
            }

            isForward -> {
                0
            }

            else -> {
                count - 1
            }
        }

        val path = current.matches[index]

        host.change {
            it.copy(
                scope = GraphScope.THIS_NOTE,
                center = path,
                selected = path,
                matchIndex = index,
                reveals = it.reveals + 1,
                linked = null,
                linkFailed = false
            )
        }
    }
}
