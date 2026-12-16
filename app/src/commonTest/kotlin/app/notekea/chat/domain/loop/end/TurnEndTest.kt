package app.notekea.chat.domain.loop.end

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.loopTurn
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.LoopPrompt
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.app.DateTool
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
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
    private val cache = NoteTextCache(contentStore = store)

    // Fails the first call of the loop's model, then replies as [engine] does.
    private val failingOnce = object : LlmEngine by engine {
        private var hasFailed = false

        override fun generate(
            messages: List<ChatMessage>,
            options: GenerationOptions
        ): Flow<String> {
            val isCall = messages.first().text.startsWith(prefix = CALLS)
            if (!isCall || hasFailed) return engine.generate(messages = messages, options = options)

            hasFailed = true

            return flow {
                throw LlmException(error = LlmError.EngineFailed)
            }
        }
    }

    private val toolsets = Toolsets(
        byKind = mapOf(
            WorkKind.ASK to listOf(ReadTool(noteTextCache = cache), AnswerTool()),
            WorkKind.WRITE to listOf(
                DateTool(),
                ChangeTools.createNote,
                ProposeTool(),
                AnswerTool()
            ),
            WorkKind.ORGANIZE to listOf(
                ReadTool(noteTextCache = cache),
                ChangeTools.addTag,
                ProposeTool(),
                AnswerTool()
            )
        )
    )

    // The model makes [calls] in turn, then [last] for every call after them.
    private fun script(work: String, calls: List<String>, last: String, marks: String = "") {
        val left = ArrayDeque(elements = calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"$work","skill":"none"}"""
                asked.startsWith(prefix = CALLS) -> left.removeFirstOrNull() ?: last
                asked.startsWith(prefix = REVIEW) -> marks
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
        task = task,
        vaultPath = VAULT,
        notes = notes.map { entry(path = it) },
        context = ActionContext(
            today = "2026-12-01",
            notes = listOf("Books/Dune", "Books/Sapiens"),
            language = language
        ),
        openNote = null
    ).toList()

    private fun callPrompts(): List<String> = engine
        .generated
        .filter { it.first().text.startsWith(prefix = CALLS) }
        .map { it.last().text }

    @Test
    fun `changes left when the next call cannot be read are reviewed before the card`() = runTest {
        script(
            work = "organize",
            calls = listOf("""{"tool":"add_tag","notes":["Dune","Sapiens"],"tag":"later"}"""),
            last = "not a call",
            marks = """{"N1":"yes","N2":"no"}"""
        )

        val card = run(task = "tag the books I rated 4 with later").last() as AgentStep.Proposed

        assertEquals(
            expected = listOf("Dune"),
            actual = card.steps.single().notes.map { it.nameWithoutExtension }
        )
    }

    // Held-out 20 (2026-12-12): the card's note from a template is dated the day the date tool read, though the
    // note was proposed before the date was read.
    @Test
    fun `the card's note from a template is dated the day read, whatever the order of the calls`() =
        runTest {
            script(
                work = "write",
                calls = listOf(
                    """{"tool":"create_note","title":"Call with Marta","template":"Templates/Meeting"}""",
                    """{"tool":"date","phrase":"tomorrow"}"""
                ),
                last = """{"tool":"propose","summary":""}"""
            )

            val card = run(
                task = "make a meeting note for my call w marta tomorrow, use the template",
                notes = listOf("Templates/Meeting.md")
            ).last() as AgentStep.Proposed

            assertEquals(
                expected = "2026-12-02",
                actual = card.steps.single().due
            )
        }

    // The chart probe: a Spanish request's card said "The flowchart … has been created" in English.
    @Test
    fun `a card's line in another language than the person's is left out, one in theirs kept`() =
        runTest {
            val tagged = """{"tool":"add_tag","notes":["Dune"],"tag":"later"}"""

            val summaries = listOf(
                "Added the tag later to Dune.",
                "Añadí la etiqueta later a Dune, como pediste."
            )

            val said = summaries.map { summary ->
                script(
                    work = "organize",
                    calls = listOf(tagged),
                    last = """{"tool":"propose","summary":"$summary"}"""
                )

                (
                    run(
                        task = "etiqueta Dune con later",
                        language = "Spanish"
                    ).last() as AgentStep.Proposed
                    ).summary
            }

            assertEquals(
                expected = listOf("", summaries.last()),
                actual = said
            )
        }

    // Practice 20 and 22 (2026-12-15): "cuánta agua llevan? y cambia el reposo" showed the change alone. A task of
    // changes alone is given no answer to fill, and a line that quotes an English note is still Spanish.
    @Test
    fun `a card says the answer to a question asked beside its changes, else its line, quotes and all`() =
        runTest {
            val answer = "El libro de Dune lo escribió Frank Herbert."
            val summary = "Cambié la línea 'The spice is in the sand and this is the note' de Dune."
            val tagged = """{"tool":"add_tag","notes":["Dune"],"tag":"later"}"""

            val said = listOf(
                "quién escribió Dune? y etiquétalo con later" to """"answer":"$answer",""",
                "etiqueta Dune con later" to ""
            ).map { (task, answered) ->
                script(
                    work = "organize",
                    calls = listOf(tagged),
                    last = """{"tool":"propose",$answered"summary":"$summary"}"""
                )

                val card = run(task = task, language = "Spanish").last() as AgentStep.Proposed
                card.summary
            }

            assertEquals(
                expected = listOf(answer, summary),
                actual = said
            )
        }

    @Test
    fun `a question is beside a change only when the message says more than it`() {
        val tasks = listOf(
            "how much garden money do i have left? add it as a line at the end of the garden plan",
            "etiqueta Dune con later; quién lo escribió?",
            "can you rename the vendor call note to Stone and Co? thanks",
            "borra la receta de pancakes, ya no la uso",
            "cuánto me queda?${PastedText.GOES_ON}ponle un total a la tabla",
            // The review of 2026-12-15: an order before the question, a change asked politely, an address's "?".
            "cambia el reposo a 20 minutos y cuánta agua llevan?",
            "can you add milk to my shopping list? thanks a lot",
            "¿puedes mover esta nota a Recetas? es la de arepas",
            "add https://www.youtube.com/watch?v=abc123 to my videos note",
            // Practice 22 (2026-12-16): the question's word with no accent asks at a sentence's start alone.
            "q se decidio en el kickoff? y agrega una tarea para avisarle a marta",
            "puedes anotar que llame a marta? es para mañana temprano",
            "Como ya terminé Dune, ¿puedes marcarlo como leído? Muchas gracias"
        )

        assertEquals(
            expected = listOf(0, 1, 5, 9),
            actual = tasks.indices.filter { ProposeTool.isAskedIn(task = tasks[it]) }
        )
    }

    @Test
    fun `an answer after a refused change is written from what the model concluded, told nothing changed`() =
        runTest {
            store.texts[RelativePath(value = "Books/Sapiens.md")] = "# Sapiens\n\ntags: read"

            script(
                work = "organize",
                calls = listOf(
                    """{"tool":"read","note":"Books/Sapiens"}""",
                    """{"tool":"add_tag","notes":"Books/Nowhere","tag":"read"}""",
                    """{"tool":"answer","text":"$CONCLUDED"}"""
                ),
                last = """{"tool":"answer","text":"$CONCLUDED"}"""
            )

            run(task = "tag Sapiens with read")

            val written = engine.generated.last().joinToString(separator = "\n") { it.text }

            assertEquals(
                expected = listOf(true, true),
                actual = listOf(CONCLUDED in written, TurnEnd.NOTHING_CHANGED in written)
            )
        }

    @Test
    fun `a call the model failed to give is asked again without telling it the call could not be read`() =
        runTest {
            script(
                work = "ask",
                calls = emptyList(),
                last = """{"tool":"answer","text":"$NONE_READ"}"""
            )

            val last = run(task = "which books have I read?", model = failingOnce).last()

            assertEquals(
                expected = listOf<Any>(AgentStep.Finished(summary = NONE_READ), false),
                actual = listOf(
                    last,
                    callPrompts().any {
                        LoopPrompt.UNREAD in it
                    }
                )
            )
        }

    @Test
    fun `a model that failed once and then replied ends a turn that found nothing as stopped, not failed`() =
        runTest {
            script(work = "ask", calls = listOf("""{"tool":"nowhere"}"""), last = "not a call")

            assertEquals(
                expected = AgentStep.Stopped(problem = null),
                actual = run(task = "which books have I read?", model = failingOnce).last()
            )
        }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val REVIEW = "A person's request changes notes"
        const val WRITTEN = "Sapiens has the read tag."
        const val CONCLUDED = "Sapiens already has the read tag set."
        const val NONE_READ = "No book is marked as read."
    }
}
