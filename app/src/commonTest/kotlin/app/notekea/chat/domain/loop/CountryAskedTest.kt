package app.notekea.chat.domain.loop

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.FakeReplyLines
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.finish.AgentFinalAnswer
import app.notekea.chat.domain.finish.ProposalCheck
import app.notekea.chat.domain.finish.ProposalReview
import app.notekea.chat.domain.finish.SearchedWords
import app.notekea.chat.domain.finish.TurnEnd
import app.notekea.chat.domain.finish.WhichNamesake
import app.notekea.chat.domain.guards.RulesOfApp
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.time.Clock

/** The country a shop is searched in is a question of the turn, as any the model asks. */
class CountryAskedTest {
    private val engine = FakeLlmEngine()
    private val json = GhostModelJson()

    private val proposal = ProposalCheck(
        CheckPlanUseCase(),
        ComposeNotesUseCase(engine, NoteTextCache(FakeNoteContentStore()), GhostTextNotesReader())
    )

    private val turnEnd =
        TurnEnd(AgentFinalAnswer(engine), proposal, ProposalReview(engine, json), replyLines = FakeReplyLines())

    private val loop = StepLoop(
        engine,
        Clock.System,
        json,
        turnEnd,
        RulesOfApp.rules,
        SearchedWords({ null }, FakeReplyLines()),
        WhichNamesake(turnEnd) { _, _ -> emptyMap() }
    )

    // The review of 2026-12-23: the card of the changes came in its place, and the search was lost without a word.
    @Test
    fun `it is asked though the turn added a change`() = runTest {
        engine.reply = { """{"tool":"web_search","query":"buy soil moisture sensor"}""" }

        val state = RulesOfApp.stateOf(
            "make a note called Garden and search online where I can buy a soil moisture sensor",
            listOf(WebSearchTool { _, _ -> Outcome.Success(emptyList()) }, AnswerTool()),
            isWeb = true,
            words = SaidWords(WordsQuestions.BUYING to listOf("buy"))
        )

        state.turn.work.change(PlannedStep(ActionKind.CREATE_NOTE, mapOf(ActionField.TITLE to "Garden")))

        val steps = flow<AgentStep> {
            with(loop) { run(state) }
        }.toList()

        assertIs<AgentStep.Asked>(steps.last())
    }
}
