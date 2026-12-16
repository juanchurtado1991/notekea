package app.notekea.chat.domain.loop.rules

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.loop.TurnSetup
import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.checks.ConditionMembers
import app.notekea.chat.domain.loop.checks.OtherTargets
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolRegistry
import app.notekea.chat.domain.tool.words.WordsReader
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache

/** The app's own rules, and a turn to ask them of. */
internal object RulesOfApp {
    private const val TODAY = "2026-12-16"
    private const val TOKENS = 4_096

    private val guide =
        VaultGuide(noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()))

    val rules: TurnRules = ChatRules.of(
        otherTargets = OtherTargets(FakeLlmEngine(), GhostModelJson(), guide),
        members = ConditionMembers(FakeLlmEngine(), GhostModelJson(), guide)
    )

    fun stateOf(
        task: String,
        tools: List<ChatTool>,
        notes: List<NoteEntry> = emptyList(),
        frame: TaskFrame? = null,
        isWeb: Boolean = false,
        words: WordsReader? = null
    ): TurnState = TurnState(
        task = task,
        context = ActionContext(today = TODAY),
        system = "",
        tools = ToolRegistry(tools = tools),
        turn = TurnSetup.contextOf(
            task = task,
            vaultPath = VAULT,
            notes = notes,
            today = TODAY,
            remembered = emptyList(),
            openNote = null,
            words = words
        ),
        budget = ContextBudget(
            llmEngine = FakeLlmEngine(),
            tokens = TOKENS,
            fixed = "",
            replyTokens = 0
        ),
        frame = frame,
        isWeb = isWeb
    )
}
