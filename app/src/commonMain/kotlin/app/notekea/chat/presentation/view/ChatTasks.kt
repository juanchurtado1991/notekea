package app.notekea.chat.presentation.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.chat.domain.tool.lookup.FetchTool
import app.notekea.chat.domain.tool.lookup.FindTool
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.lookup.SearchTool
import app.notekea.chat.domain.tool.lookup.TasksTool
import app.notekea.chat.domain.tool.web.WebSearchTool
import app.notekea.chat.presentation.model.AgentMoveLine
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatGoal
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.model.TaskLines
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaStatusRing
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.chat_agent_change
import app.notekea.resources.chat_agent_fetch
import app.notekea.resources.chat_agent_find
import app.notekea.resources.chat_agent_look
import app.notekea.resources.chat_agent_memory
import app.notekea.resources.chat_agent_read
import app.notekea.resources.chat_agent_search
import app.notekea.resources.chat_agent_tasks
import app.notekea.resources.chat_agent_web_search
import app.notekea.resources.chat_agent_worked
import app.notekea.resources.chat_goal_app
import app.notekea.resources.chat_goal_cards
import app.notekea.resources.chat_goal_chart
import app.notekea.resources.chat_goal_look
import app.notekea.resources.chat_goal_none
import app.notekea.resources.chat_goal_organize
import app.notekea.resources.chat_goal_steps
import app.notekea.resources.chat_goal_steps_toggle
import app.notekea.resources.chat_goal_web
import app.notekea.resources.chat_goal_write
import app.notekea.resources.chat_step_composing
import app.notekea.resources.chat_step_planning
import app.notekea.resources.chat_step_working
import app.notekea.resources.chat_step_writing

private const val MARK_DP = 12
private const val ELLIPSIS = "…"

/**
 * What an answer did and is doing, folded under one line (the developer, 2026-12-07): what it sets out to do, and the
 * step under way or how many it took; open, each step it left and each move, a move made again counted once.
 */
@Composable
internal fun ChatTasks(
    entry: ChatEntry,
    onMemoryForget: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isGoing = entry.isAnswering && entry.step != ChatStep.DONE

    val hasNone = entry.passed.isEmpty() && entry.moves.isEmpty()
    val isEmpty = hasNone && !isGoing
    if (isEmpty) return

    var isOpen by remember(key1 = entry.id) { mutableStateOf(value = false) }

    // A line of the memory the task matched stays in sight, with its Forget.
    val (memory, moves) = entry.moves.partition { it.move == MemoryLines.MOVE }

    // While the turn works, its last move is the one under way (a web search takes a while): it turns, not ticked.
    val going = moves.lastOrNull()?.takeIf {
        isGoing && entry.step == ChatStep.WORKING
    }

    val folded = TaskLines.folded(moves = moves)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        memory.forEach { line ->
            ChatMemoryStep(
                text = textOf(line = line),
                onForget = { onMemoryForget(line.target) }
            )
        }

        val now = going?.let { textOf(line = it) } ?: textOf(step = entry.step)
        val count = entry.passed.size + folded.size
        val detail = if (isGoing) now else replyString(Res.string.chat_goal_steps, count)

        Header(
            text = "${goalOf(goal = entry.goal)} · $detail",
            isDone = !isGoing,
            isOpen = isOpen,
            onToggle = { isOpen = !isOpen }
        )

        if (isOpen) {
            Column(
                modifier = Modifier.padding(start = NotekeaDimensions.SpacingL),
                verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
            ) {
                entry.passed.forEach {
                    TaskLine(text = textOf(step = it).removeSuffix(suffix = ELLIPSIS))
                }

                folded.forEach { (line, times) ->
                    val text = textOf(line = line)
                    val counted = if (times > 1) "$text ×$times" else text

                    TaskLine(
                        text = counted,
                        isDone = line !== going
                    )
                }

                val isStepShown = isGoing && going == null
                if (isStepShown) TaskLine(text = textOf(step = entry.step), isDone = false)
            }
        }
    }
}

@Composable
private fun Header(text: String, isDone: Boolean, isOpen: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(shape = MaterialTheme.shapes.small)
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .clickable(role = Role.Button, onClick = onToggle),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Mark(isDone = isDone)

        Text(
            text = text,
            modifier = Modifier.weight(weight = 1f, fill = false),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Icon(
            imageVector = if (isOpen) NotekeaIcons.Collapse else NotekeaIcons.Expand,
            contentDescription = replyString(resource = Res.string.chat_goal_steps_toggle),
            modifier = Modifier.size(size = MARK_DP.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Mark(isDone: Boolean) {
    Box(
        modifier = Modifier.size(size = MARK_DP.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isDone) {
            Icon(
                imageVector = NotekeaIcons.Checked,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        } else {
            NotekeaStatusRing(fraction = null)
        }
    }
}

@Composable
private fun TaskLine(text: String, isDone: Boolean = true) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Mark(isDone = isDone)

        val color = if (isDone) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurface
        }

        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun textOf(step: ChatStep): String = when (step) {
    ChatStep.PLANNING -> replyString(resource = Res.string.chat_step_planning)
    ChatStep.COMPOSING -> replyString(resource = Res.string.chat_step_composing)
    ChatStep.WORKING -> replyString(resource = Res.string.chat_step_working)
    ChatStep.WRITING, ChatStep.DONE -> replyString(resource = Res.string.chat_step_writing)
}

@Composable
private fun textOf(line: AgentMoveLine): String = when (line.move) {
    SearchTool.NAME -> replyString(Res.string.chat_agent_search, line.target)
    ReadTool.NAME -> replyString(Res.string.chat_agent_read, line.target)
    FindTool.NAME -> replyString(Res.string.chat_agent_find, line.target)
    FetchTool.NAME -> replyString(Res.string.chat_agent_fetch, line.target)
    MemoryLines.MOVE -> replyString(Res.string.chat_agent_memory, line.target)
    WebSearchTool.NAME -> replyString(Res.string.chat_agent_web_search, line.target)
    TasksTool.NAME -> replyString(resource = Res.string.chat_agent_tasks)
    else -> otherOf(line = line)
}

// Any other move by what it does: a change it prepared, a look at something, or a figure worked out.
@Composable
private fun otherOf(line: AgentMoveLine): String = when {
    line.isChange -> replyString(Res.string.chat_agent_change, line.target)
    line.target.isNotBlank() -> replyString(Res.string.chat_agent_look, line.target)
    else -> replyString(resource = Res.string.chat_agent_worked)
}

@Composable
private fun goalOf(goal: ChatGoal?): String {
    val said = when (goal) {
        ChatGoal.LOOK -> Res.string.chat_goal_look
        ChatGoal.WRITE -> Res.string.chat_goal_write
        ChatGoal.CARDS -> Res.string.chat_goal_cards
        ChatGoal.CHART -> Res.string.chat_goal_chart
        ChatGoal.ORGANIZE -> Res.string.chat_goal_organize
        ChatGoal.WEB -> Res.string.chat_goal_web
        ChatGoal.APP -> Res.string.chat_goal_app
        null -> Res.string.chat_goal_none
    }

    return replyString(resource = said)
}

@Preview
@Composable
private fun ChatTasksPreview() {
    NotekeaPreviewThemes {
        ChatTasks(
            entry = ChatPreviewData.writing.copy(
                step = ChatStep.WORKING,
                passed = listOf(ChatStep.PLANNING),
                moves = listOf(
                    AgentMoveLine(move = SearchTool.NAME, target = "sleep"),
                    AgentMoveLine(move = ReadTool.NAME, target = "Atomic Habits")
                )
            )
        )
    }
}
