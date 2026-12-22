package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.replies.HelpGuide
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * "¿Cómo creo un click listener en Android?" was routed to help with the app, and the chat said Notekea cannot do it
 * (the developer, 2026-12-14). A "how do I" of no topic of the app's guide is a question for the notes.
 */
class HelpOffGuideTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(FakeNoteContentStore())

    private val guide = HelpGuide.of(
        "# Create a note\nwords: create a note, crear una nota, creo una nota\n\nPress {newNote}.\n"
    )

    private val turn = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(WorkKind.ASK to listOf(ReadTool(cache), AnswerTool()))
        ),
        helpGuide = { guide }
    )

    private suspend fun firstOf(task: String, webWords: String = ""): AgentStep {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> {
                    """{"work":"help"}"""
                }

                ReadingReply.ASKED in asked -> {
                    ReadingReply.of(web = webWords)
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
            task,
            VAULT,
            listOf(entry("Arepas.md")),
            ActionContext("2026-12-14", notes = listOf("Arepas")),
            null
        ).toList()

        return steps.first()
    }

    @Test
    fun `a how-to of no topic of the guide is asked of the notes, one of the guide is help`() = runTest {
        assertEquals(
            listOf(
                AgentStep.Routed(WorkKind.ASK),
                AgentStep.Replied(WorkKind.HELP)
            ),
            listOf(
                firstOf("como creo un click listener en android"),
                firstOf("como creo una nota")
            )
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
        const val PERSON_ASKED = "You say whether a request asks to find out about a private"
    }
}
