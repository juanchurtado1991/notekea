package app.notekea.chat.domain.finish

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.FakeReplyLines
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.guards.RulesOfApp
import app.notekea.chat.domain.prompt.AnswerLinks
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The web links of the text a card would write lead where the turn has been, and those of the person's note stay. */
class CardLinksTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

    // The turn's end on [step] of the note, which holds [body], after the chat's [answers] and with the pages [read].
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
            AgentFinalAnswer(engine),
            ProposalCheck(
                CheckPlanUseCase(),
                ComposeNotesUseCase(engine, NoteTextCache(store), GhostTextNotesReader())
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

    // Of an open set of web tasks (2026-12-28): one letter written as three, and the page was read a turn before.
    @Test
    fun `an address altered in text appended is the one an earlier answer linked, also two answers before`() = runTest {
        val line = "El tren sale cada hora"

        // The site's name, or the word the prompt shows in its place, as the model wrote it that time.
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

    // The review of 2026-12-29: a change of a made-up link alone was refused, and a list's titles went with theirs.
    @Test
    fun `the words of a made-up link are still added`() = runTest {
        val step = stepOf(
            stepOn(
                ActionKind.APPEND_TEXT,
                ActionField.TEXT to "- [Dune](https://made.up/a): a desert planet"
            )
        )
        assertEquals("- Dune: a desert planet", only(step).text)
    }

    // The person's own links are nobody's to check: one that leads nowhere, one never opened, one written by hand.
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
