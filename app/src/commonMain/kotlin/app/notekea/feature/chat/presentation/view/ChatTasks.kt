package app.notekea.feature.chat.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.feature.chat.presentation.model.AgentMoveLine
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatStep
import app.notekea.feature.chat.presentation.model.TaskLines
import app.notekea.resources.Res
import app.notekea.resources.chat_goal_steps

private const val ELLIPSIS = "…"

@Composable
internal fun ChatTasks(
    entry: ChatEntry,
    onMemoryForget: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isGoing = entry.isAnswering

    val (memory, moves) = entry.moves.partition { it.move == MemoryLines.MOVE }

    val going = moves.lastOrNull()?.takeIf {
        isGoing && entry.step == ChatStep.WORKING
    }

    val folded = TaskLines.folded(moves)

    val isHeaderShown = isGoing || folded.isNotEmpty()

    var isOpen by rememberSaveable(entry.id) { mutableStateOf(false) }

    Column(modifier, Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        memory.forEach { line ->
            ChatMemoryStep(taskTextOf(line), { onMemoryForget(line.target) })
        }

        if (isHeaderShown) {
            TaskHeader(
                headerOf(
                    entry,
                    folded.size,
                    isGoing,
                    going
                ),
                !isGoing,
                isOpen,
                { isOpen = !isOpen }
            )
        }

        if (isHeaderShown && isOpen) {
            Column(
                Modifier.padding(start = NotekeaDimensions.SpacingL),
                Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
            ) {
                entry.passed.forEach {
                    TaskLine(stepTextOf(step = it).removeSuffix(ELLIPSIS))
                }

                folded.forEach { (line, times) ->
                    TaskLine(
                        taskTextOf(line),
                        times,
                        line !== going
                    )
                }

                val isStepShown = isGoing && going == null
                if (isStepShown) TaskLine(stepTextOf(entry.step), isDone = false)
            }
        }
    }
}

@Composable
private fun headerOf(
    entry: ChatEntry,
    count: Int,
    isGoing: Boolean,
    going: AgentMoveLine?
): String {
    val now = going?.let { taskTextOf(it) } ?: stepTextOf(entry.step)
    val detail = if (isGoing) now else replyString(Res.string.chat_goal_steps, count)
    val goal = entry.goal?.let { goalTextOf(it) }
    return listOfNotNull(goal, detail).joinToString(" · ")
}
