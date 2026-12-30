package app.notekea.feature.chat.domain.loop

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.finish.AgentFinalAnswer
import app.notekea.feature.chat.domain.finish.ProposalCheck
import app.notekea.feature.chat.domain.finish.ProposalReview
import app.notekea.feature.chat.domain.finish.SearchedWords
import app.notekea.feature.chat.domain.finish.TurnEnd
import app.notekea.feature.chat.domain.finish.WhichNamesake
import app.notekea.feature.chat.domain.guards.RulesOfApp
import app.notekea.feature.chat.domain.language.FakeReplyLines
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.writing.ComposeNotesUseCase
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class CountryAskedTest {
    private val engine = FakeLlmEngine()
    private val json = GhostModelJson()

    private val proposal = ProposalCheck(
        CheckPlanUseCase(),
        ComposeNotesUseCase(engine, NoteTextCache(FakeNoteContentStore()), GhostTextNotesReader(), GhostModelJson())
    )

    private val turnEnd =
        TurnEnd(AgentFinalAnswer(engine, json), proposal, ProposalReview(engine, json), replyLines = FakeReplyLines())

    private val loop = StepLoop(
        engine,
        Clock.System,
        json,
        turnEnd,
        RulesOfApp.rules,
        SearchedWords({ null }, FakeReplyLines()),
        WhichNamesake(turnEnd) { _, _ -> emptyMap() }
    )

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
