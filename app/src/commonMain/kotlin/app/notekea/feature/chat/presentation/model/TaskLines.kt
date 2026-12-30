package app.notekea.feature.chat.presentation.model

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
