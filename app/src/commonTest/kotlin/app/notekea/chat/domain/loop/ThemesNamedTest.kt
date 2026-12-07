package app.notekea.chat.domain.loop

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.app.ShowTools
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The Mac's probes, 2026-12-05 and 2026-12-06: in an empty vault the app's themes were the only names the E4B read,
 * and a note's work made them a folder ("Themes"), a tag searched ("sky") and a new folder's options. They are named
 * to the work that sets a theme alone.
 */
class ThemesNamedTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())

    private val toolsets = Toolsets(
        byKind = mapOf(
            WorkKind.WRITE to listOf(AnswerTool()),
            WorkKind.APP to ShowTools.of(setTheme = { true }) + AnswerTool()
        )
    )

    @Test
    fun `the themes are named to the work that sets one, never to a note's`() = runTest {
        val named = listOf("write", "app").map { work ->
            "Themes: sky" in promptOf(work = work)
        }

        assertEquals(
            expected = listOf(false, true),
            actual = named
        )
    }

    private suspend fun promptOf(work: String): String {
        engine.generated.clear()

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"$work","skill":"none"}"""
                asked.startsWith(prefix = CALLS) -> """{"tool":"answer","text":"Done."}"""
                else -> "no"
            }
        }

        loopTurn(engine = engine, cache = cache, toolsets = toolsets)(
            task = "crea una carpeta",
            vaultPath = VAULT,
            notes = emptyList(),
            context = ActionContext(
                today = "2026-12-07",
                themes = listOf("sky", "harbor")
            ),
            openNote = null
        ).toList()

        val prompt = engine.generated.first { it.first().text.startsWith(prefix = CALLS) }
        return prompt.last().text
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
    }
}
