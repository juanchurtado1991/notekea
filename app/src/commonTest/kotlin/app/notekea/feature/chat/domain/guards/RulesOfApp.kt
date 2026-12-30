package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.context.ContextBudget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.model.WordsReader
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolRegistry
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.Asked
import app.notekea.feature.chat.domain.understand.WorkKind

internal object RulesOfApp {
    private const val TODAY = "2026-12-16"

    private val guide = VaultGuide(NoteTextCache(FakeNoteContentStore()))

    val rules: TurnRules = ChatRules.of(
        ConditionMembers(FakeLlmEngine(), GhostModelJson(), guide, OneOrMore(FakeLlmEngine(), GhostModelJson()))
    )

    fun stateOf(task: TurnTask, tools: List<ChatTool>, words: WordsReader): TurnState = stateOf(
        task.said,
        tools,
        words = words,
        task = task
    )

    fun stateOf(
        said: String,
        tools: List<ChatTool>,
        notes: List<NoteEntry> = emptyList(),
        frame: TaskFrame? = null,
        isWeb: Boolean = false,
        words: WordsReader? = null,
        kind: WorkKind? = null,
        reading: Asked? = null,
        today: String = TODAY,
        tokens: Int = 4_096,
        history: List<ChatExchange> = emptyList(),
        names: List<String> = emptyList(),
        searched: List<String> = emptyList(),
        task: TurnTask = TurnTask(said),
        lastNotes: List<String> = emptyList(),
        waiting: List<ActionStep> = emptyList()
    ): TurnState = TurnState(
        ActionContext(today, notes = names, history = history, searched = searched, waiting = waiting),
        "",
        ToolRegistry(tools),
        ToolContext(
            VAULT,
            notes,
            task,
            null,
            CalendarDate.ofIso(today),
            lastNotes = lastNotes,
            frame = frame,
            routed = kind,
            reading = reading,
            words = words,
            said = history.map { it.question }
        ),
        ContextBudget(
            FakeLlmEngine(),
            tokens,
            "",
            0
        ),
        isWeb = isWeb
    )
}
