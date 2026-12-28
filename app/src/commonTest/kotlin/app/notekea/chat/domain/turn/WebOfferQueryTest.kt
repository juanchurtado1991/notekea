package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A turn that offers the web names what it would search for, as [app.notekea.chat.domain.finish.WebQuery] says. */
class WebOfferQueryTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val arepas = RelativePath("Recipes/Arepas.md")

    private val turn = loopTurn(
        engine,
        cache,
        Toolsets(
            listOf(WorkKind.ASK, WorkKind.WRITE, WorkKind.ORGANIZE).associateWith {
                listOf(ReadTool(cache), AnswerTool())
            }
        ),
        // The note the request means when it names it.
        FrameSource { task, _, _, _, _, _, _, _ ->
            TaskFrame(
                listOf(FrameTarget(arepas)).filter {
                    "Arepas" in task.text
                },
                FrameCount.ONE,
                listOf(arepas)
            )
        }
    )

    @Test
    fun `an answer the notes lack offers the web for what the request asks`() = runTest {
        assertEquals(
            true to "ranas",
            offeredFor("ask", "investiga qué comen las ranas")
        )
    }

    // "crea notas sobre gemma 4" searched, found nothing and offered nothing (the developer, 2026-12-14).
    @Test
    fun `a note to write the notes have nothing for offers the web too`() = runTest {
        assertEquals(
            true to "ranas",
            offeredFor("write", "crea notas sobre ranas")
        )
    }

    // "averigua cuántas páginas tiene dune y ponlo en su nota" (practice web, 2026-12-17) offered nothing.
    @Test
    fun `a change that needs what the notes lack offers the web, a note to tag not there does not`() = runTest {
        assertEquals(
            listOf(true to "ranas", false to null, false to null),
            listOf(
                offeredFor(
                    "organize",
                    "averigua qué comen las ranas y ponlo en Arepas"
                ),
                offeredFor("organize", "tag the note about frogs"),
                offeredFor("organize", "add the tag frogs to my Berlin note")
            )
        )
    }

    private suspend fun offeredFor(work: String, task: String): Pair<Boolean, String?> {
        store.texts[arepas] = "Mix the flour with water."
        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of(work)
                }

                ReadingReply.ASKED in asked -> {
                    if ("ponlo" in messages.last().text) {
                        ReadingReply.of(AskedChange.ADD_TEXT)
                    } else {
                        ReadingReply.of()
                    }
                }

                asked.startsWith(RouteReply.PERSON_ASKED) -> {
                    RouteReply.NO_PERSON
                }

                asked.startsWith("You say what a request") -> {
                    """{"query":"ranas"}"""
                }

                asked.startsWith(LOOP_PROMPT) && calls++ == 0 -> {
                    """{"tool":"read","note":"Arepas"}"""
                }

                asked.startsWith(LOOP_PROMPT) -> {
                    """{"tool":"answer","text":"Not there."}"""
                }

                asked.startsWith("Say how much") -> {
                    """{"holds":"part"}"""
                }

                asked.startsWith("Write the answer") -> {
                    "The notes do not say what frogs eat."
                }

                else -> {
                    ""
                }
            }
        }

        val steps = turn(
            TurnTask(task),
            VAULT,
            listOf(entry(arepas.value)),
            ActionContext("2026-12-14", notes = listOf("Recipes/Arepas")),
            null
        ).toList()

        val last = steps.last() as AgentStep.Finished
        return last.isWebOffered to last.webTopic
    }
}
