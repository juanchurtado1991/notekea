package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.change.Namesakes
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.TurnState

internal object SharedNames {
    fun of(call: ToolCall, state: TurnState): ToolResult? {
        val named = listOf(call.text(NOTE)) + call.list(NOTES)

        return named
            .filter { it.isNotEmpty() }
            .firstNotNullOfOrNull { name ->
                val group = Namesakes.groupOf(name, state.turn)
                val paths = group.map { it.bare() }
                val named = if (group.isEmpty()) group else Namesakes.meantOf(group, state.turn)
                val framed = state.frame?.meant?.bare()
                val meant = named.singleOrNull()?.bare() ?: framed?.takeIf { it in paths }
                val offered = meant?.let { listOf(it) } ?: paths
                val isHeld = paths.isNotEmpty() && !isChosen(name, offered, state)
                val told = toldOf(name, paths, named.size == paths.size, meant)
                if (isHeld) ToolResult(told) else null
            }
    }

    private fun isChosen(name: String, offered: List<String>, state: TurnState): Boolean {
        val path = name.removeSuffix(RelativePath.MARKDOWN_EXTENSION)
        val named = offered.firstOrNull { nameKeyOf(it) == nameKeyOf(path) } ?: return false
        return offered.size == 1 || !state.told.add(Told.PATH_OFFERED, named)
    }

    private fun toldOf(name: String, paths: List<String>, isAll: Boolean, meant: String?): String {
        val shared = "(${paths.size} notes are named \"$name\": ${paths.joinToString()}."

        return when {
            isAll -> {
                "$shared The task means them all: call again with each whole path.)"
            }

            meant != null -> {
                "$shared The task means $meant: call again with that whole path.)"
            }

            else -> {
                "$shared Call again with the whole path of the one the task means, or with each when it " +
                    "means them all.)"
            }
        }
    }

    private const val NOTE = "note"
    private const val NOTES = "notes"
}
