package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.replies.HelpGuide
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A "how do I" of no topic of the app's guide is a question for the notes. */
class HelpOffGuideTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(FakeNoteContentStore())

    private val guide = HelpGuide.of(
        "# Create a note\nPress {newNote}.\n"
    )

    private val turn = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(WorkKind.ASK to listOf(ReadTool(cache), AnswerTool()))
        ),
        helpGuide = { guide }
    )

    private suspend fun firstOf(task: String, webWords: String = "", topics: String = "\"0\""): AgentStep {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    """{"work":"help"}"""
                }

                ReadingReply.ASKED in asked -> {
                    ReadingReply.of(web = webWords)
                }

                asked.startsWith(TOPICS_ASKED) -> {
                    """{"topics":[$topics]}"""
                }

                asked.startsWith(PERSON_ASKED) -> {
                    """{"person":"no"}"""
                }

                else -> {
                    """{"tool":"answer","text":"Not there."}"""
                }
            }
        }

        val steps = turn(
            TurnTask(task),
            VAULT,
            listOf(entry("Arepas.md")),
            ActionContext("2026-12-14", notes = listOf("Arepas")),
            null
        ).toList()

        return steps.first()
    }

    // The topics were found by lists of English and Spanish words: a how-to in German was never help.
    @Test
    fun `a how-to of no topic of the guide is asked of the notes, one of the guide is help in any language`() =
        runTest {
            assertEquals(
                listOf(
                    AgentStep.Routed(WorkKind.ASK),
                    AgentStep.Replied(WorkKind.HELP, topics = guide.topics),
                    AgentStep.Replied(WorkKind.HELP, topics = guide.topics)
                ),
                listOf(
                    firstOf("como creo un click listener en android"),
                    firstOf("como creo una nota", topics = "\"1\""),
                    firstOf("wie lege ich eine Notiz an?", topics = "\"1\"")
                )
            )
        }

    @Test
    fun `a how-to whose topics could not be read stays help, with none told`() = runTest {
        assertEquals(
            List(2) { AgentStep.Replied(WorkKind.HELP) },
            listOf("como creo una nota", "wie lege ich eine Notiz an?").map { firstOf(it, topics = "") }
        )
    }

    // The web offer's own request, 2026-12-14: "Busca en internet: como arreglo un iphone" was explained as how to
    // search the web in Notekea.
    @Test
    fun `a how-to that asks the web in its own words is searched, not help`() = runTest {
        val first = firstOf(
            "Busca en internet: como arreglo un iphone",
            "Busca en internet"
        )

        assertEquals(
            AgentStep.Routed(WorkKind.WEB),
            first
        )
    }

    private companion object {
        const val TOPICS_ASKED = "You find what a person's question is about in the guide"
        const val PERSON_ASKED = "You say whether a request asks to find out about a private"
    }
}
