package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.guards.RulesOfApp
import app.notekea.feature.chat.domain.language.FakeReplyLines
import app.notekea.feature.chat.domain.prompt.AnswerLinks
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.writing.ComposeNotesUseCase
import app.notekea.feature.chat.domain.writing.ReadPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class CardLinksTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

    private suspend fun stepOf(
        step: PlannedStep,
        body: String = "# Trip\n",
        answers: List<String> = emptyList(),
        read: List<ReadPage> = emptyList(),
        said: String = "add it to my trip note"
    ): AgentStep {
        store.texts[NOTE] = body
        val propose = ProposeTool(true)

        val state = RulesOfApp.stateOf(
            said,
            listOf(propose),
            listOf(entry(NOTE.value)),
            history = answers.map { ChatExchange("how do I get there?", it) }
        )

        read.forEach(state.turn.web::keep)
        state.turn.work.change(step)

        val end = TurnEnd(
            AgentFinalAnswer(engine, GhostModelJson()),
            ProposalCheck(
                CheckPlanUseCase(),
                ComposeNotesUseCase(engine, NoteTextCache(store), GhostTextNotesReader(), GhostModelJson())
            ),
            ProposalReview(engine, GhostModelJson()),
            replyLines = FakeReplyLines()
        )

        val call = ToolCall(propose.name, mapOf(ProposeTool.SUMMARY to ""))
        return end.stepOf(call, propose, state, false) {}
    }

    private fun stepOn(kind: ActionKind, vararg fields: Pair<ActionField, String>) =
        PlannedStep(kind, mapOf(ActionField.NOTE to "Trip") + fields)

    private fun only(step: AgentStep) = (step as AgentStep.Proposed).steps.single()

    @Test
    fun `an address altered in text appended is the one an earlier answer linked, also two answers before`() = runTest {
        val line = "El tren sale cada hora"

        val texts = listOf("trenes.es", AnswerLinks.LABEL).map { label ->
            val step = stepOf(
                stepOn(ActionKind.APPEND_TEXT, ActionField.TEXT to "- $line [$label](https://trenes.es/lisboooa)"),
                answers = listOf("$line [$label]($TRAIN).", "De nada.")
            )
            only(step).text
        }

        assertEquals(List<String?>(2) { "- $line [trenes.es]($TRAIN)" }, texts)
    }

    @Test
    fun `an altered address in a task, a property and a changed line is taken out of it, or set right when cited by its site`() =
        runTest {
            val read = listOf(ReadPage(TRAIN, "Trenes a Lisboa."))
            val altered = "https://trenes.es/lisbona"
            val cited = "[trenes.es]($TRAIN)"

            val steps = listOf(
                stepOn(ActionKind.ADD_TASK, ActionField.TEXT to "Comprar en $altered"),
                stepOn(
                    ActionKind.SET_PROPERTY,
                    ActionField.PROPERTY to "web",
                    ActionField.VALUE to altered
                ),
                stepOn(
                    ActionKind.CHANGE_LINE,
                    ActionField.LINE to "- Tren",
                    ActionField.TEXT to "- Tren: [trenes.es]($altered)"
                )
            ).map { only(stepOf(it, "# Trip\n\n- Tren\n", read = read)) }

            assertEquals(
                listOf<String?>("Comprar en trenes.es", "trenes.es", "- Tren: $cited"),
                listOf(steps[0].text, steps[1].value, steps[2].text)
            )
        }

    @Test
    fun `the words of a made-up link are still added`() = runTest {
        val step = stepOf(
            stepOn(ActionKind.APPEND_TEXT, ActionField.TEXT to "- [Dune](https://made.up/a): a desert planet")
        )
        assertEquals("- Dune: a desert planet", only(step).text)
    }

    @Test
    fun `the links the person's note holds stay in appended text and a changed line`() = runTest {
        val read = listOf(ReadPage("https://dead.org/home", "A page of that site."))

        val texts = OWN.lines().flatMap { line ->
            listOf(
                stepOn(ActionKind.APPEND_TEXT, ActionField.TEXT to "Again, $line"),
                stepOn(ActionKind.CHANGE_LINE, ActionField.LINE to line, ActionField.TEXT to "Later, $line")
            ).map { only(stepOf(it, "# Trip\n\n$OWN\n", read = read)).text }
        }

        assertEquals(OWN.lines().flatMap { listOf<String?>("Again, $it", "Later, $it") }, texts)
    }

    @Test
    fun `the links the person's note holds stay in a rewrite`() = runTest {
        val body = "# Trip\n\n$OWN\n"
        val rewritten = "# Trip\n\n## Links\n\n$OWN"
        engine.reply = { rewritten }

        val step = stepOf(
            stepOn(ActionKind.REWRITE_NOTE, ActionField.TEXT to "put the links under a heading"),
            body,
            read = listOf(ReadPage("https://dead.org/home", "A page of that site.")),
            said = "put the links of my trip note under a heading"
        )

        assertEquals(
            "$rewritten\n",
            only(step)
                .content
                .single()
                .text
        )
    }

    private companion object {
        val NOTE = RelativePath("Trip.md")
        const val TRAIN = "https://trenes.es/lisboa"

        const val OWN = "The old map [dead.org](https://dead.org/gone) is here\n" +
            "The ferry [timetable](https://ferry.org/a_(b)?x=1#c) is here\n" +
            "By hand https://hand.org/ and [[https://hand.org/b](https://hand.org/b)] are here"
    }
}
