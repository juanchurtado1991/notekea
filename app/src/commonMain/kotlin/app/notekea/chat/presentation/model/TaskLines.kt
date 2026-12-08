package app.notekea.chat.presentation.model

/**
 * The moves of a turn as its list shows them: one made again right after itself is one line, with how many times
 * ("Read the CV ×3"): a list of the same line seven times said nothing (the developer, 2026-12-07).
 */
internal object TaskLines {
    fun folded(moves: List<AgentMoveLine>): List<Pair<AgentMoveLine, Int>> =
        moves.fold(initial = emptyList()) { lines, move ->
            val last = lines.lastOrNull()

            if (last?.first == move) {
                lines.dropLast(n = 1) + (move to last.second + 1)
            } else {
                lines + (move to 1)
            }
        }
}
