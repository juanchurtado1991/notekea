package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

/**
 * How a loop turn ends: its answer shown as written and ended with the sources of the notes it names, and a model that
 * cannot run said as the model's failure, not as a turn that stopped.
 */
class LoopEndTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val arepas = RelativePath("Recipes/Arepas.md")

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.ASK to listOf(
                ReadTool(cache),
                AnswerTool()
            )
        )
    )

    private suspend fun stepsOf(
        task: String,
        frames: FrameSource = FrameSource.NONE
    ): List<AgentStep> = loopTurn(engine, cache, toolsets, frames)(
        TurnTask(task),
        VAULT,
        listOf(entry(arepas.value)),
        ActionContext("2026-11-27", notes = listOf("Recipes/Arepas")),
        null
    ).toList()

    @Test
    fun `an answer is shown as it is written, then ends with the note it names as its source`() = runTest {
        store.texts[arepas] = "Mix 2½ cups of warm water with the flour."
        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) && calls++ == 0 -> """{"tool":"read","note":"Arepas"}"""
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"2½ cups."}"""
                asked.startsWith("Write the answer") -> ANSWER
                else -> ""
            }
        }

        val steps = stepsOf("how much water do the arepas take?")
        val last = steps.last() as AgentStep.Finished

        assertEquals(
            listOf<Any?>(true, ANSWER, listOf(arepas)),
            listOf(
                steps.any {
                    it is AgentStep.Writing && it.answer == ANSWER
                },
                last.summary,
                last.sources.map { it.note }
            )
        )
    }

    // Auto-Test 3.3-20 (2026-12-28): a good opinion of the trip's note was shown with no source.
    @Test
    fun `an opinion that never names the note it was asked of has it as its source`() = runTest {
        store.texts[arepas] = "Mix 2½ cups of warm water with the flour."

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) && !messages.last().text.contains("warm water") -> READ
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"Muy buena."}"""
                asked.startsWith("Say how much") -> """{"holds":"part"}"""
                asked.startsWith("Write the answer") -> "Me parece muy buena."
                else -> ""
            }
        }

        val meant = TaskFrame(listOf(FrameTarget(arepas)), FrameCount.ONE, listOf(arepas))

        val sources = listOf(meant, meant.copy(targets = listOf(FrameTarget(arepas, isGuessed = true)))).map { frame ->
            val steps = stepsOf("¿qué opinas de esta receta?") { _, _, _, _, _, _, _, _ -> frame }
            (steps.last() as AgentStep.Finished).sources.map { it.note }
        }

        assertEquals(listOf(listOf(arepas), emptyList()), sources)
    }

    @Test
    fun `the not found reply is never shown as it is written`() = runTest {
        store.texts[arepas] = "Mix the flour with water."

        val shown = listOf("NOT_FOUND", "NOT_FOUND. The notes do not say.").map { reply ->
            var calls = 0

            engine.reply = { messages ->
                val asked = messages.first().text

                when {
                    asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                    asked.startsWith(LOOP_PROMPT) && calls++ == 0 -> """{"tool":"read","note":"Arepas"}"""
                    asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"Not there."}"""
                    asked.startsWith("Write the answer") -> reply
                    else -> ""
                }
            }

            stepsOf("when do the arepas go in the oven?").filter {
                it is AgentStep.Writing && it.answer != null
            }
        }

        assertEquals(listOf(emptyList(), emptyList()), shown)
    }

    // Holdout web 6 (2026-12-12): a neighbour's phone the notes lack was offered to the web twice. An answer that
    // would offer the web asks whether the task is about a private person, who gets none.
    @Test
    fun `an answer the notes lack asks if it is of a private person, who gets no web`() = runTest {
        store.texts[arepas] = "Mix the flour with water. Marta brings the cheese."

        val offered = listOf("no", "yes").map { person ->
            var calls = 0

            engine.reply = { messages ->
                val asked = messages.first().text

                when {
                    asked.startsWith(ROUTER_PROMPT) -> {
                        RouteReply.of("ask")
                    }

                    asked.startsWith("You say whether a request asks to find out about a private") -> {
                        """{"person":"$person"}"""
                    }

                    asked.startsWith(LOOP_PROMPT) && calls++ == 0 -> {
                        """{"tool":"read","note":"Arepas"}"""
                    }

                    asked.startsWith(LOOP_PROMPT) -> {
                        """{"tool":"answer","text":"Not there."}"""
                    }

                    asked.startsWith("Write the answer") -> {
                        "NOT_FOUND"
                    }

                    else -> {
                        ""
                    }
                }
            }

            val last = stepsOf("where does Marta from the arepas night work?").last()
            (last as AgentStep.Finished).isWebOffered
        }

        assertEquals(
            listOf(true, false),
            offered
        )
    }

    // The developer, 2026-12-10 (held-out web 1 and 2): the web is offered under an answer that says what the notes
    // lack, not under one they answer whole, and never for a private person.
    @Test
    fun `an answer offers the web when it says what the notes lack, never whole or for a person`() = runTest {
        store.texts[arepas] = "Mix the flour with water. Marta brings the cheese."

        val answers = listOf(
            Triple("Mix the flour with water [1].", "all", "no"),
            Triple("Mix the flour with water [1]. El reposo no aparece.", "part", "no"),
            Triple("Marta brings the cheese [1]. Her number is not there.", "part", "yes")
        )

        val offered = answers.map { (answer, held, person) ->
            var calls = 0

            engine.reply = { messages ->
                val asked = messages.first().text

                when {
                    asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                    asked.startsWith(PERSON_ASKED) -> """{"person":"$person"}"""
                    asked.startsWith(LOOP_PROMPT) && calls++ == 0 -> """{"tool":"read","note":"Arepas"}"""
                    asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"Found."}"""
                    asked.startsWith("Say how much") -> """{"holds":"$held"}"""
                    asked.startsWith("Write the answer") -> answer
                    else -> ""
                }
            }

            val last = stepsOf(task = "how do I make the arepas?").last() as AgentStep.Finished
            last.isWebOffered to last.isPersonWithheld
        }

        // Holdout web 6, 2026-12-12: no web was asked, so nothing says a person is not searched.
        assertEquals(
            listOf(false to false, true to false, false to false),
            offered
        )
    }

    // Review, 2026-12-12: "busca en internet el teléfono de Marta y guárdalo en una nota" stays a write, its web a
    // private person's: the router's answer carries to the end, asked once, and no web is offered.
    @Test
    fun `a write that asks the web for a private person offers none, the person asked once`() = runTest {
        store.texts[arepas] = "Mix the flour with water. Marta brings the cheese."
        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of("write")
                }

                ReadingReply.ASKED in asked -> {
                    ReadingReply.of(web = "busca en internet")
                }

                asked.startsWith("You say whether a request asks to find out about a private") -> {
                    """{"person":"yes"}"""
                }

                asked.startsWith(LOOP_PROMPT) && calls++ == 0 -> {
                    """{"tool":"read","note":"Arepas"}"""
                }

                asked.startsWith(LOOP_PROMPT) -> {
                    """{"tool":"answer","text":"Not there."}"""
                }

                asked.startsWith("Write the answer") -> {
                    "NOT_FOUND"
                }

                else -> {
                    ""
                }
            }
        }

        val task = "busca en internet el teléfono de Marta y guárdalo en una nota"
        val last = stepsOf(task).last()

        val asked = engine.generated.count { prompt ->
            prompt
                .first()
                .text
                .startsWith("You say whether a request asks to find out about a private")
        }

        assertEquals(
            listOf<Any>(false, true, 1),
            listOf(
                (last as AgentStep.Finished).isWebOffered,
                last.isPersonWithheld,
                asked
            )
        )
    }

    @Test
    fun `a model that cannot be run ends the turn as its failure`() = runTest {
        engine.failure = LlmError.EngineFailed

        assertEquals(
            AgentStep.Failed(LlmError.EngineFailed),
            stepsOf("how much water do the arepas take?").last()
        )
    }

    // The review of 2026-12-19 (L1): the model failing on the final answer left it empty, which read as the notes
    // lacking it, and the web was offered instead of the failure.
    @Test
    fun `a model that fails on the final answer, with no answer of the move's own, ends the turn as its failure`() =
        runTest {
            store.texts[arepas] = "Mix 2½ cups of warm water with the flour."
            var calls = 0

            engine.reply = { messages ->
                val asked = messages.first().text

                when {
                    asked.startsWith(ROUTER_PROMPT) -> {
                        RouteReply.of("ask")
                    }

                    asked.startsWith(LOOP_PROMPT) && calls++ == 0 -> {
                        """{"tool":"read","note":"Arepas"}"""
                    }

                    asked.startsWith(LOOP_PROMPT) -> {
                        """{"tool":"answer","text":""}"""
                    }

                    asked.startsWith("Write the answer") -> {
                        throw LlmException(LlmError.EngineFailed)
                    }

                    else -> {
                        ""
                    }
                }
            }

            assertEquals(
                AgentStep.Failed(LlmError.EngineFailed),
                stepsOf("how much water do the arepas take?").last()
            )
        }

    private companion object {
        const val READ = """{"tool":"read","note":"Arepas"}"""
        const val PERSON_ASKED = "You say whether a request asks to find out about a private"
        const val ANSWER = "The Arepas note says 2½ cups of warm water."
    }
}
