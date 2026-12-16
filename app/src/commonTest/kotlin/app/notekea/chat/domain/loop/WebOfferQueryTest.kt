package app.notekea.chat.domain.loop

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameSource
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.route.AskedChange
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A turn that offers the web names what it would search for, as [app.notekea.chat.domain.loop.web.WebQuery] says. */
class WebOfferQueryTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(contentStore = store)
    private val arepas = RelativePath(value = "Recipes/Arepas.md")

    private val turn = loopTurn(
        engine = engine,
        cache = cache,
        toolsets = Toolsets(
            byKind = listOf(WorkKind.ASK, WorkKind.WRITE, WorkKind.ORGANIZE).associateWith {
                listOf(ReadTool(noteTextCache = cache), AnswerTool())
            }
        ),
        // The note the request means when it names it.
        frames = FrameSource { task, _, _, _, _, _, _ ->
            TaskFrame(
                targets = listOf(FrameTarget(note = arepas)).filter {
                    "Arepas" in task
                },
                count = FrameCount.ONE,
                candidates = listOf(arepas)
            )
        }
    )

    @Test
    fun `an answer the notes lack offers the web for what the request asks`() = runTest {
        assertEquals(
            expected = true to "ranas",
            actual = offeredFor(work = "ask", task = "investiga qué comen las ranas")
        )
    }

    // "crea notas sobre gemma 4" searched, found nothing and offered nothing (the developer, 2026-12-14).
    @Test
    fun `a note to write the notes have nothing for offers the web too`() = runTest {
        assertEquals(
            expected = true to "ranas",
            actual = offeredFor(work = "write", task = "crea notas sobre ranas")
        )
    }

    // "averigua cuántas páginas tiene dune y ponlo en su nota" (practice web, 2026-12-17) offered nothing.
    @Test
    fun `a change that needs what the notes lack offers the web, a note to tag not there does not`() =
        runTest {
            assertEquals(
                expected = listOf(true to "ranas", false to null, false to null),
                actual = listOf(
                    offeredFor(
                        work = "organize",
                        task = "averigua qué comen las ranas y ponlo en Arepas"
                    ),
                    offeredFor(work = "organize", task = "tag the note about frogs"),
                    offeredFor(work = "organize", task = "add the tag frogs to my Berlin note")
                )
            )
        }

    private suspend fun offeredFor(work: String, task: String): Pair<Boolean, String?> {
        store.texts[arepas] = "Mix the flour with water."
        var calls = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> {
                    """{"work":"$work","skill":"none"}"""
                }

                ReadingReply.ASKED in asked -> {
                    if ("ponlo" in messages.last().text) {
                        ReadingReply.of(AskedChange.ADD_TEXT)
                    } else {
                        ReadingReply.of()
                    }
                }

                asked.startsWith(prefix = "You say what a request") -> {
                    """{"query":"ranas"}"""
                }

                asked.startsWith(prefix = CALLS) && calls++ == 0 -> {
                    """{"tool":"read","note":"Arepas"}"""
                }

                asked.startsWith(prefix = CALLS) -> {
                    """{"tool":"answer","text":"Not there."}"""
                }

                asked.startsWith(prefix = "Say how much") -> {
                    """{"holds":"part"}"""
                }

                asked.startsWith(prefix = "Write the answer") -> {
                    "The notes do not say what frogs eat."
                }

                else -> {
                    ""
                }
            }
        }

        val steps = turn(
            task = task,
            vaultPath = VAULT,
            notes = listOf(entry(path = arepas.value)),
            context = ActionContext(today = "2026-12-14", notes = listOf("Recipes/Arepas")),
            openNote = null
        ).toList()

        val last = steps.last() as AgentStep.Finished
        return last.isWebOffered to last.webTopic
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
    }
}
