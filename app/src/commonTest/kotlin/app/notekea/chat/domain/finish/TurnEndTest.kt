package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.guards.RulesOfApp
import app.notekea.chat.domain.loop.LoopPrompt
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.app.CalculateTool
import app.notekea.chat.domain.tools.app.DateTool
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.RunTurnUseCase
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.REVIEW_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.llm.domain.loopTasks
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * How a turn ends when it does not end on a call of its own: the steps out with changes added, an answer after a
 * refused change, and a model that failed once and then replied.
 */
class TurnEndTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    // Fails the first call of the loop's model, then replies as [engine] does.
    private val failingOnce = object : LlmEngine by engine {
        private var hasFailed = false

        override fun generate(
            messages: List<ChatMessage>,
            options: GenerationOptions
        ): Flow<String> {
            val isCall = messages.isLoopCall()
            if (!isCall || hasFailed) return engine.generate(messages, options)

            hasFailed = true

            return flow {
                throw LlmException(LlmError.EngineFailed)
            }
        }
    }

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.ASK to listOf(ReadTool(cache), AnswerTool()),
            WorkKind.WRITE to listOf(
                DateTool(),
                ChangeTools.createNote,
                ProposeTool(),
                AnswerTool()
            ),
            WorkKind.ORGANIZE to listOf(
                ReadTool(cache),
                CalculateTool(),
                ChangeTools.addTag,
                ProposeTool(),
                AnswerTool()
            )
        )
    )

    // The model makes [calls] in turn, then [last] for every call after them.
    private fun script(work: String, calls: List<String>, last: String, marks: String = "") {
        val left = ArrayDeque(calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of(work)
                asked.startsWith(LOOP_PROMPT) -> left.removeFirstOrNull() ?: last
                asked.startsWith(REVIEW_PROMPT) -> marks
                "template: the words" in asked -> """{"template":"the template","holds":""}"""
                else -> WRITTEN
            }
        }
    }

    private suspend fun run(
        task: String,
        model: LlmEngine = engine,
        language: String? = null,
        notes: List<String> = listOf("Books/Dune.md", "Books/Sapiens.md")
    ): List<AgentStep> = loopTurn(engine = model, cache = cache, toolsets = toolsets)(
        TurnTask(task),
        VAULT,
        notes.map { entry(it) },
        ActionContext(
            "2026-12-01",
            notes = listOf("Books/Dune", "Books/Sapiens"),
            language = language
        ),
        null
    ).toList()

    @Test
    fun `changes left when the next call cannot be read are reviewed before the card`() = runTest {
        script(
            "organize",
            listOf("""{"tool":"add_tag","notes":["Dune","Sapiens"],"tag":"later"}"""),
            "not a call",
            """{"N1":"yes","N2":"no"}"""
        )

        val card = run(task = "tag the books I rated 4 with later").last() as AgentStep.Proposed

        assertEquals(
            listOf("Dune"),
            card.steps
                .single()
                .notes
                .map { it.nameWithoutExtension }
        )
    }

    @Test
    fun `a card tells the figures of its answer that nothing backs`() = runTest {
        val proposed = """{"tool":"propose","answer":"Tem 870 páginas.","summary":""}"""
        script("organize", listOf("""{"tool":"add_tag","notes":["Dune"],"tag":"depois"}"""), proposed)
        val card = run("quantas páginas tem Dune? e marca-o com depois").last() as AgentStep.Proposed

        assertEquals(listOf("870") to emptyList<ActionProblem>(), card.unbacked to card.leftOut)
    }

    // The final review (2026-12-28): the check left a note out, and nobody was told.
    @Test
    fun `a note left out of the card as not asked for is told by its path`() = runTest {
        script(
            "organize",
            listOf("""{"tool":"add_tag","notes":["Dune","Sapiens"],"tag":"später"}"""),
            """{"tool":"propose","summary":""}""",
            """{"N1":"yes","N2":"no"}"""
        )

        val card = run("markiere meine Romane mit später").last() as AgentStep.Proposed
        assertEquals(listOf<ActionProblem>(ActionProblem.NotesUnasked(listOf("Books/Sapiens"))), card.leftOut)
    }

    // The final review (2026-12-28): six of fourteen recipes tagged, on a card that looked like the whole task.
    @Test
    fun `a card of a turn cut short says it may not be all, and one the model ended does not`() = runTest {
        val dune = """{"tool":"add_tag","notes":["Dune"],"tag":"später"}"""

        val told = listOf("not a call", """{"tool":"propose","summary":""}""").map { last ->
            script("organize", listOf(dune), last)
            val card = run("markiere jedes meiner Bücher mit später").last() as AgentStep.Proposed
            card.leftOut
        }

        assertEquals(listOf(listOf(ActionProblem.EndedEarly), emptyList()), told)
    }

    @Test
    fun `a card proposed because the calls were repeated says it may not be all`() = runTest {
        val dune = """{"tool":"add_tag","notes":["Dune"],"tag":"später"}"""

        // Made once, then three times more.
        script("organize", List(4) { dune }, """{"tool":"propose","summary":""}""")
        val card = run("markiere jedes meiner Bücher mit später").last() as AgentStep.Proposed

        assertEquals(listOf<ActionProblem>(ActionProblem.EndedEarly), card.leftOut)
    }

    // The steps out, the model is made to end: it proposes what it has.
    @Test
    fun `a card proposed because the steps ran out says it may not be all`() = runTest {
        val tags = List(RunTurnUseCase.MAX_STEPS - 1) { at ->
            """{"tool":"add_tag","notes":["Dune"],"tag":"shelf$at"}"""
        }

        script("organize", tags, """{"tool":"propose","summary":""}""")
        val task = "tag Dune with ${tags.indices.joinToString { "shelf$it" }}"
        val card = run(task).last() as AgentStep.Proposed

        assertEquals(
            listOf<Any>(tags.size, listOf(ActionProblem.EndedEarly)),
            listOf(card.steps.size, card.leftOut)
        )
    }

    // Held-out 20 (2026-12-12): the card's note from a template is dated the day the date tool read, though the
    // note was proposed before the date was read.
    @Test
    fun `the card's note from a template is dated the day read, whatever the order of the calls`() = runTest {
        script(
            "write",
            listOf(
                """{"tool":"create_note","title":"Call with Marta","template":"Templates/Meeting"}""",
                """{"tool":"date","phrase":"tomorrow"}"""
            ),
            """{"tool":"propose","summary":""}"""
        )

        val card = run(
            task = "make a meeting note for my call w marta tomorrow, use the template",
            notes = listOf("Templates/Meeting.md")
        ).last() as AgentStep.Proposed

        assertEquals(
            "2026-12-02",
            card.steps.single().due
        )
    }

    // The chart probe: a Spanish request's card said "The flowchart … has been created" in English.
    @Test
    fun `a card's line in another language than the person's is left out, one in theirs kept`() = runTest {
        val tagged = """{"tool":"add_tag","notes":["Dune"],"tag":"later"}"""

        val summaries = listOf(
            "Added the tag later to Dune.",
            "Añadí la etiqueta later a Dune, como pediste."
        )

        val said = summaries.map { summary ->
            script(
                "organize",
                listOf(tagged),
                """{"tool":"propose","summary":"$summary"}"""
            )

            (
                run(
                    task = "etiqueta Dune con later",
                    language = "Spanish"
                ).last() as AgentStep.Proposed
            ).summary
        }

        assertEquals(
            listOf("", summaries.last()),
            said
        )
    }

    // Practice 20 and 22 (2026-12-15): "cuánta agua llevan? y cambia el reposo" showed the change alone. A task of
    // changes alone is given no answer to fill, and a line that quotes an English note is still Spanish.
    @Test
    fun `a card says the answer to a question asked beside its changes, else its line, quotes and all`() = runTest {
        val answer = "El libro de Dune lo escribió Frank Herbert."
        val summary = "Cambié la línea 'The spice is in the sand and this is the note' de Dune."
        val tagged = """{"tool":"add_tag","notes":["Dune"],"tag":"later"}"""

        val said = listOf(
            "quién escribió Dune? y etiquétalo con later" to """"answer":"$answer",""",
            "etiqueta Dune con later" to ""
        ).map { (task, answered) ->
            script(
                "organize",
                listOf(tagged),
                """{"tool":"propose",$answered"summary":"$summary"}"""
            )

            val card = run(task = task, language = "Spanish").last() as AgentStep.Proposed
            card.summary to card.isAnswer
        }

        assertEquals(
            listOf(answer to true, summary to false),
            said
        )
    }

    @Test
    fun `an answer beside a change keeps no link it made up, and is kept in whatever language it came`() = runTest {
        val answer = "The book of Dune was written by Frank Herbert in the notes [web](https://dune.example)."

        script(
            "organize",
            listOf("""{"tool":"add_tag","notes":["Dune"],"tag":"later"}"""),
            """{"tool":"propose","answer":"$answer","summary":""}"""
        )

        val card = run("quién escribió Dune? y etiquétalo con later", language = "Spanish").last()

        assertEquals(
            "The book of Dune was written by Frank Herbert in the notes web.",
            (card as AgentStep.Proposed).summary
        )
    }

    @Test
    fun `an answer beside a change is written again when its figure is not the one a tool worked out`() = runTest {
        val said = listOf("The two are 5,900 pages.", "The two are 4,800 pages.").map { answer ->
            script(
                "organize",
                listOf(
                    """{"tool":"calculate","expression":"4500 + 300"}""",
                    """{"tool":"add_tag","notes":["Dune"],"tag":"later"}"""
                ),
                """{"tool":"propose","answer":"$answer","summary":"Tagged Dune."}"""
            )

            val card = run("how many pages are Dune and Sapiens? and tag Dune with later").last()
            (card as AgentStep.Proposed).summary
        }

        assertEquals(listOf(WRITTEN, "The two are 4,800 pages."), said)
    }

    @Test
    fun `an answer after a refused change is written from what the model concluded, told nothing changed`() = runTest {
        store.texts[RelativePath("Books/Sapiens.md")] = "# Sapiens\n\ntags: read"

        script(
            "organize",
            listOf(
                """{"tool":"read","note":"Books/Sapiens"}""",
                """{"tool":"add_tag","notes":"Books/Nowhere","tag":"read"}""",
                """{"tool":"answer","text":"$CONCLUDED"}"""
            ),
            """{"tool":"answer","text":"$CONCLUDED"}"""
        )

        run("tag Sapiens with read")

        val written = engine.generated.last().joinToString("\n") { it.text }

        assertEquals(
            listOf(true, true),
            listOf(CONCLUDED in written, TurnEnd.NOTHING_CHANGED in written)
        )
    }

    @Test
    fun `a call the model failed to give is asked again without telling it the call could not be read`() = runTest {
        script(
            "ask",
            emptyList(),
            """{"tool":"answer","text":"$NONE_READ"}"""
        )

        val last = run("which books have I read?", failingOnce).last()

        assertEquals(
            listOf<Any>(AgentStep.Finished(NONE_READ), false),
            listOf(
                last,
                engine.loopTasks().any {
                    LoopPrompt.UNREAD in it
                }
            )
        )
    }

    @Test
    fun `a model that failed once and then replied ends a turn that found nothing as stopped, not failed`() = runTest {
        script("ask", listOf("""{"tool":"nowhere"}"""), "not a call")

        assertEquals(
            AgentStep.Stopped(null),
            run("which books have I read?", failingOnce).last()
        )
    }

    @Test
    fun `an option of the model's question that is a note's path stands for it, and no name does, at the root too`() {
        val notes = listOf("Clients/Harbor.md", "Clients/Quay.md", "Travel.md").map { entry(it) }
        val state = RulesOfApp.stateOf("tag the client", listOf(AskUserTool()), notes)
        val options = listOf("Clients/Harbor", "Quay", "Travel")

        val call = ToolCall(
            AskUserTool.NAME,
            mapOf(AskUserTool.QUESTION to "Which one?", AskUserTool.OPTIONS to options.joinToString("\n"))
        )

        assertEquals(
            AgentStep.Asked("Which one?", options, choices = mapOf(options[0] to Chosen(notes[0].file.path))),
            EndQuestion(null) { _, _ -> null }.askedBy(call, state)
        )
    }

    private companion object {
        const val WRITTEN = "Sapiens has the read tag."
        const val CONCLUDED = "Sapiens already has the read tag set."
        const val NONE_READ = "No book is marked as read."
    }
}
