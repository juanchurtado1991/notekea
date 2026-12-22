package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.app.ShowTools
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The app's themes are named only to the work that sets a theme. */
class ThemesNamedTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(FakeNoteContentStore())

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.WRITE to listOf(AnswerTool()),
            WorkKind.APP to ShowTools.of(setTheme = { true }) + AnswerTool()
        )
    )

    @Test
    fun `the themes are named to the work that sets one, never to a note's`() = runTest {
        val named = listOf("write", "app").map { work ->
            "Themes: sky" in promptOf(work)
        }

        assertEquals(
            listOf(false, true),
            named
        )
    }

    private suspend fun promptOf(work: String): String {
        engine.generated.clear()

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of(work)
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"Done."}"""
                else -> "no"
            }
        }

        loopTurn(engine = engine, cache = cache, toolsets = toolsets)(
            TurnTask("crea una carpeta"),
            VAULT,
            emptyList(),
            ActionContext(
                "2026-12-07",
                themes = listOf("sky", "harbor")
            ),
            null
        ).toList()

        val prompt = engine.generated.first { it.isLoopCall() }
        return prompt.last().text
    }
}
