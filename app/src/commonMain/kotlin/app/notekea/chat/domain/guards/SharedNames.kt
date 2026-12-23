package app.notekea.chat.domain.guards

import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/**
 * A call that names a note by a bare name several notes share (Home/Budget 2026, Work/Budget 2026): what the model is
 * told, from what the task's frame says it means: the note meant, each of them, or ask. The bare name is the whole
 * path of one at the root: called once it was offered, or when the frame means that note alone, it names it.
 */
internal object SharedNames {
    /** What the model is told when [call] names a note by a bare name several notes share; else null. */
    fun of(call: ToolCall, state: TurnState): ToolResult? {
        val named = listOf(call.text(NOTE)) + call.list(NOTES)

        return named
            .filter { it.isNotEmpty() }
            .firstNotNullOfOrNull { name ->
                val paths = state.turn.sharing(name)
                val meant = meantOf(paths, state.frame)
                val isHeld = paths.isNotEmpty() && !isChosen(name, meant.ifEmpty { paths }, state)
                val told = toldOf(name, paths, meant, state.frame)
                if (isHeld) ToolResult(told, isAsking = meant.size > 1) else null
            }
    }

    // Those of [paths] the frame says the task means; none when it says nothing of them, or means them all.
    private fun meantOf(paths: List<String>, frame: TaskFrame?): List<String> = frame
        ?.takeUnless { it.isSeveral }
        ?.notes
        ?.map { it.bare() }
        ?.filter { it in paths }
        .orEmpty()

    // Whether [name] is the path of one of the notes [offered], the only one or offered before in the turn.
    private fun isChosen(name: String, offered: List<String>, state: TurnState): Boolean {
        val path = name.removeSuffix(RelativePath.MARKDOWN_EXTENSION)
        val named = offered.firstOrNull { nameKeyOf(it) == nameKeyOf(path) } ?: return false
        return offered.size == 1 || !state.told.add(Told.PATH_OFFERED, named)
    }

    private fun toldOf(name: String, paths: List<String>, meant: List<String>, frame: TaskFrame?): String {
        val shared = "(${paths.size} notes are named \"$name\": ${paths.joinToString()}."

        return when {
            frame?.isSeveral == true -> {
                "$shared The task means them all: call again with each whole path.)"
            }

            meant.size == 1 -> {
                "$shared The task means ${meant.single()}: call again with that whole path.)"
            }

            meant.size > 1 -> {
                "$shared The task means one of them and does not say which: ask_user with " +
                    "${meant.joinToString()} as the options.)"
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
