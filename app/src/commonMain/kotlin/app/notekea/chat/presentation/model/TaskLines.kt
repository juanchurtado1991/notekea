package app.notekea.chat.presentation.model

/**
 * A turn's moves as its list shows them: a move repeated right after itself is one line with its count ("Read the CV
 * ×3").
 */
internal object TaskLines {
    fun folded(moves: List<AgentMoveLine>): List<Pair<AgentMoveLine, Int>> = moves.fold(emptyList()) { lines, move ->
        val last = lines.lastOrNull()

        if (last?.first == move) {
            lines.dropLast(n = 1) + (move to last.second + 1)
        } else {
            lines + (move to 1)
        }
    }
}
