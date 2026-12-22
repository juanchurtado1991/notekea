package app.notekea.chat.domain.guards

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.model.WordsReader
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.turn.TurnSetup
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache

/** The app's own rules, and a turn to ask them of. */
internal object RulesOfApp {
    private const val TODAY = "2026-12-16"

    private val guide = VaultGuide(NoteTextCache(FakeNoteContentStore()))

    val rules: TurnRules = ChatRules.of(
        OtherTargets(FakeLlmEngine(), GhostModelJson(), guide),
        ConditionMembers(FakeLlmEngine(), GhostModelJson(), guide)
    ) { _, _ -> false }

    fun stateOf(
        task: String,
        tools: List<ChatTool>,
        notes: List<NoteEntry> = emptyList(),
        frame: TaskFrame? = null,
        isWeb: Boolean = false,
        words: WordsReader? = null,
        kind: WorkKind? = null,
        reading: Asked? = null,
        today: String = TODAY,
        tokens: Int = 4_096
    ): TurnState = TurnState(
        ActionContext(today),
        "",
        ToolRegistry(tools),
        ToolContext(
            VAULT,
            notes,
            TurnTask(task),
            null,
            CalendarDate.ofIso(today),
            TurnSetup.countryOf(task, emptyList()),
            frame = frame,
            routed = kind,
            reading = reading,
            words = words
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
