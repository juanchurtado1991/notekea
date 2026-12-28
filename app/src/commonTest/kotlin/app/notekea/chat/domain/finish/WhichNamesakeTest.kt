package app.notekea.chat.domain.finish

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.FakeReplyLines
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.guards.RulesOfApp
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ChangeTool
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which of the notes of one name a change is to is asked in its place, unless what it changes says it. */
class WhichNamesakeTest {
    private val engine = FakeLlmEngine()
    private val json = GhostModelJson()

    private val proposal = ProposalCheck(
        CheckPlanUseCase(),
        ComposeNotesUseCase(engine, NoteTextCache(FakeNoteContentStore()), GhostTextNotesReader())
    )

    private val texts = mapOf(
        RelativePath("Casa/Compras.md") to "- [ ] Leite\n- [ ] Sabão",
        RelativePath("Loja/Compras.md") to "- [ ] Sabão"
    )

    private val which = WhichNamesake(
        TurnEnd(AgentFinalAnswer(engine), proposal, ProposalReview(engine, json), replyLines = FakeReplyLines())
    ) { _, _ -> texts }

    private fun stateOf(task: String, tool: ChangeTool): TurnState =
        RulesOfApp.stateOf(task, listOf(tool), texts.keys.map { entry(it.value) } + entry("Festa.md"))

    private suspend fun optionsOf(tool: ChangeTool, state: TurnState, vararg arguments: Pair<String, String>) =
        which.askedOf(ToolCall(tool.name, mapOf(*arguments)), state, tool)?.options

    @Test
    fun `a task or a line in one of them alone says which, one in both does not`() = runTest {
        val tick = ChangeTools.completeTask
        val change = ChangeTools.changeLine

        assertEquals(
            listOf(null, OPTIONS, null),
            listOf(
                optionsOf(tick, stateOf("marca o leite", tick), "note" to "Casa/Compras", "text" to "Leite"),
                optionsOf(tick, stateOf("marca o sabão", tick), "note" to "Casa/Compras", "text" to "Sabão"),
                optionsOf(
                    change,
                    stateOf("troca leite por aveia", change),
                    "note" to "Casa/Compras",
                    "line" to "- [ ] Leite",
                    "text" to "- [ ] Aveia"
                )
            )
        )
    }

    @Test
    fun `the note a link leads to is asked about as the one it goes in`() = runTest {
        val link = ChangeTools.link
        val state = stateOf("põe em Festa um link para Compras", link)
        assertEquals(OPTIONS, optionsOf(link, state, "note" to "Festa", "target" to "Loja/Compras"))
    }

    @Test
    fun `the note this turn makes is no namesake to ask about`() = runTest {
        val append = ChangeTools.append
        val state = stateOf("cria uma nota Compras e escreve pão", append)
        state.turn.work.change(PlannedStep(ActionKind.CREATE_NOTE, mapOf(ActionField.TITLE to "Compras")))

        assertEquals(null, optionsOf(append, state, "note" to "Compras", "text" to "pão"))
    }

    private companion object {
        val OPTIONS = listOf("Casa/Compras", "Loja/Compras")
    }
}
