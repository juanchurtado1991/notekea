package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.lookup.SearchTool
import app.notekea.chat.presentation.model.AgentMoveLine
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatGoal
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.model.TaskLines
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.chat_goal_steps

private const val ELLIPSIS = "…"

/**
 * What an answer did and is doing, folded under one line (the developer, 2026-12-07): what it sets out to do, and the
 * step under way or how many moves it made; open, each step it left and each move, a move made again counted once.
 */
@Composable
internal fun ChatTasks(
    entry: ChatEntry,
    onMemoryForget: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isGoing = entry.isAnswering && entry.step != ChatStep.DONE

    // A line of the memory the task matched stays in sight, with its Forget.
    val (memory, moves) = entry.moves.partition { it.move == MemoryLines.MOVE }

    // While the turn works, its last move is the one under way (a web search takes a while): it turns, not ticked.
    val going = moves.lastOrNull()?.takeIf {
        isGoing && entry.step == ChatStep.WORKING
    }

    val folded = TaskLines.folded(moves = moves)

    // A reply of the chat's own (a greeting, help) made no move: nothing to fold.
    val isHeaderShown = isGoing || folded.isNotEmpty()

    // Saved per entry, so steps opened stay open when the list scrolls them away and back.
    var isOpen by rememberSaveable(entry.id) { mutableStateOf(value = false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        memory.forEach { line ->
            ChatMemoryStep(
                text = taskTextOf(line = line),
                onForget = { onMemoryForget(line.target) }
            )
        }

        if (isHeaderShown) {
            TaskHeader(
                text = headerOf(
                    entry = entry,
                    count = folded.size,
                    isGoing = isGoing,
                    going = going
                ),
                isDone = !isGoing,
                isOpen = isOpen,
                onToggle = { isOpen = !isOpen }
            )
        }

        if (isHeaderShown && isOpen) {
            Column(
                modifier = Modifier.padding(start = NotekeaDimensions.SpacingL),
                verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
            ) {
                entry.passed.forEach {
                    TaskLine(text = stepTextOf(step = it).removeSuffix(suffix = ELLIPSIS))
                }

                folded.forEach { (line, times) ->
                    TaskLine(
                        text = taskTextOf(line = line),
                        times = times,
                        isDone = line !== going
                    )
                }

                val isStepShown = isGoing && going == null
                if (isStepShown) TaskLine(text = stepTextOf(step = entry.step), isDone = false)
            }
        }
    }
}

// The goal, when the router has said it, and the step under way or the moves made: "Look in your notes · Steps: 3".
@Composable
private fun headerOf(
    entry: ChatEntry,
    count: Int,
    isGoing: Boolean,
    going: AgentMoveLine?
): String {
    val now = going?.let { taskTextOf(line = it) } ?: stepTextOf(step = entry.step)
    val detail = if (isGoing) now else replyString(Res.string.chat_goal_steps, count)
    val goal = entry.goal?.let { goalTextOf(goal = it) }
    return listOfNotNull(goal, detail).joinToString(separator = " · ")
}

@Preview
@Composable
private fun ChatTasksPreview() {
    NotekeaPreviewThemes {
        ChatTasks(
            entry = ChatPreviewData.writing.copy(
                step = ChatStep.WORKING,
                passed = listOf(ChatStep.PLANNING),
                goal = ChatGoal.LOOK,
                moves = listOf(
                    AgentMoveLine(move = SearchTool.NAME, target = "sleep"),
                    AgentMoveLine(move = ReadTool.NAME, target = "Atomic Habits")
                )
            )
        )
    }
}
