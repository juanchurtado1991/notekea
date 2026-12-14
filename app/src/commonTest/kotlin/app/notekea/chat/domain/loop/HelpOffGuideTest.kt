package app.notekea.chat.domain.loop

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.help.HelpGuide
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
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())

    private val guide = HelpGuide.of(
        markdown = "# Create a note\nwords: create a note, crear una nota, creo una nota\n\nPress {newNote}.\n"
    )

    private val turn = loopTurn(
        engine = engine,
        cache = cache,
        toolsets = Toolsets(
            byKind = mapOf(WorkKind.ASK to listOf(ReadTool(noteTextCache = cache), AnswerTool()))
        ),
        helpGuide = { guide }
    )

    private suspend fun firstOf(task: String, webWords: String = ""): AgentStep {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> {
                    """{"work":"help"}"""
                }

                asked.startsWith(prefix = WEB_ASKED) && webWords.isNotEmpty() -> {
                    """{"words":"$webWords","web":"yes"}"""
                }

                asked.startsWith(prefix = WEB_ASKED) -> {
                    """{"words":"","web":"no"}"""
                }

                asked.startsWith(prefix = PERSON_ASKED) -> {
                    """{"person":"no"}"""
                }

                else -> {
                    """{"tool":"answer","text":"Not there."}"""
                }
            }
        }

        val steps = turn(
            task = task,
            vaultPath = VAULT,
            notes = listOf(entry(path = "Arepas.md")),
            context = ActionContext(today = "2026-12-14", notes = listOf("Arepas")),
            openNote = null
        ).toList()

        return steps.first()
    }

    @Test
    fun `a how-to of no topic of the guide is asked of the notes, one of the guide is help`() =
        runTest {
            assertEquals(
                expected = listOf(
                    AgentStep.Routed(kind = WorkKind.ASK),
                    AgentStep.Replied(kind = WorkKind.HELP)
                ),
                actual = listOf(
                    firstOf(task = "como creo un click listener en android"),
                    firstOf(task = "como creo una nota")
                )
            )
        }

    // The web offer's own request, 2026-12-14: "Busca en internet: como arreglo un iphone" was explained as how to
    // search the web in Notekea.
    @Test
    fun `a how-to that asks the web in its own words is searched, not help`() = runTest {
        val first = firstOf(
            task = "Busca en internet: como arreglo un iphone",
            webWords = "Busca en internet"
        )

        assertEquals(
            expected = AgentStep.Routed(kind = WorkKind.WEB),
            actual = first
        )
    }

    private companion object {
        const val WEB_ASKED =
            "You say whether a request to a person's notes app asks to use the web"
        const val PERSON_ASKED = "You say whether a request asks to find out about a private"
    }
}
