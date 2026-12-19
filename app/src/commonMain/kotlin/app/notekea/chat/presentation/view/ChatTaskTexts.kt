package app.notekea.chat.presentation.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.lookup.FindTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.lookup.SearchTool
import app.notekea.chat.domain.tools.lookup.TasksTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.presentation.model.AgentMoveLine
import app.notekea.chat.presentation.model.ChatGoal
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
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
import app.notekea.resources.chat_goal_organize
import app.notekea.resources.chat_goal_web
import app.notekea.resources.chat_goal_write
import app.notekea.resources.chat_step_composing
import app.notekea.resources.chat_step_planning
import app.notekea.resources.chat_step_working
import app.notekea.resources.chat_step_writing

/** A step of the chat's own, in the chat's language. */
@Composable
internal fun stepTextOf(step: ChatStep): String = when (step) {
    ChatStep.PLANNING -> replyString(resource = Res.string.chat_step_planning)
    ChatStep.COMPOSING -> replyString(resource = Res.string.chat_step_composing)
    ChatStep.WORKING -> replyString(resource = Res.string.chat_step_working)
    ChatStep.WRITING, ChatStep.DONE -> replyString(resource = Res.string.chat_step_writing)
}

/** A move by what it does: a look-up named by its tool, else a change prepared, a look, or a figure worked out. */
@Composable
internal fun taskTextOf(line: AgentMoveLine): String = when (line.move) {
    SearchTool.NAME -> replyString(Res.string.chat_agent_search, line.target)
    ReadTool.NAME -> replyString(Res.string.chat_agent_read, line.target)
    FindTool.NAME -> replyString(Res.string.chat_agent_find, line.target)
    FetchTool.NAME -> replyString(Res.string.chat_agent_fetch, line.target)
    MemoryLines.MOVE -> replyString(Res.string.chat_agent_memory, line.target)
    WebSearchTool.NAME -> replyString(Res.string.chat_agent_web_search, line.target)
    TasksTool.NAME -> replyString(resource = Res.string.chat_agent_tasks)
    else -> otherTextOf(line = line)
}

@Composable
private fun otherTextOf(line: AgentMoveLine): String = when {
    line.isChange -> replyString(Res.string.chat_agent_change, line.target)
    line.target.isNotBlank() -> replyString(Res.string.chat_agent_look, line.target)
    else -> replyString(resource = Res.string.chat_agent_worked)
}

/** What a turn sets out to do, as its folded steps are titled. */
@Composable
internal fun goalTextOf(goal: ChatGoal): String {
    val said = when (goal) {
        ChatGoal.LOOK -> Res.string.chat_goal_look
        ChatGoal.WRITE -> Res.string.chat_goal_write
        ChatGoal.CARDS -> Res.string.chat_goal_cards
        ChatGoal.CHART -> Res.string.chat_goal_chart
        ChatGoal.ORGANIZE -> Res.string.chat_goal_organize
        ChatGoal.WEB -> Res.string.chat_goal_web
        ChatGoal.APP -> Res.string.chat_goal_app
    }

    return replyString(resource = said)
}

@Preview
@Composable
private fun stepTextOfPreview() {
    NotekeaPreviewThemes { Text(text = stepTextOf(step = ChatStep.WORKING)) }
}

@Preview
@Composable
private fun taskTextOfPreview() {
    NotekeaPreviewThemes {
        Text(
            text = taskTextOf(
                line = AgentMoveLine(move = "write_note", target = "Profile", isChange = true)
            )
        )
    }
}

@Preview
@Composable
private fun goalTextOfPreview() {
    NotekeaPreviewThemes { Text(text = goalTextOf(goal = ChatGoal.CARDS)) }
}
