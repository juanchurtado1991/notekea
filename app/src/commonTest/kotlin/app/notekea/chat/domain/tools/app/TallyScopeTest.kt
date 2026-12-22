package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A tally with no note read yet checks its figures against the notes the question is asked of, not the whole vault
 * (the code review of 2026-12-01).
 */
class TallyScopeTest {
    private val home = RelativePath("Home.md")
    private val trip = RelativePath("Trip.md")

    private val store = FakeNoteContentStore().apply {
        texts[home] = "Plumber: 120"
        texts[trip] = "Lunch: 45"
    }

    private val tally = TallyTool(NoteTextCache(store))

    private suspend fun said(items: String, how: String = "sum"): String = tally
        .run(
            call = ToolCall(
                TallyTool.NAME,
                mapOf("how" to how, "items" to items)
            ),
            context = ToolContext(
                VAULT,
                listOf(home, trip).map { entry(it.value) },
                "how much did the house cost?",
                home,
                scope = setOf(home)
            )
        ).forModel
        .substringBefore(".")

    @Test
    fun `a figure written only outside the notes the question is asked of is refused`() = runTest {
        assertEquals(
            listOf("tally sum of 1: 120\nCounted:\n- 120: Plumber: 120", "tally: not worked out"),
            listOf(said("120 | Plumber"), said("45 | Lunch"))
        )
    }

    // Practice 1 (2026-12-15): what is left of a budget, asked as one difference of eight figures, came out as 1190.
    @Test
    fun `a difference is of two figures, more are told to be worked out as one expression`() = runTest {
        assertEquals(
            true,
            "(a + b) - (c + d)" in tally
                .run(
                    ToolCall(
                        TallyTool.NAME,
                        mapOf("how" to "difference", "items" to "120 | Plumber\n45 | Lunch\n45 | Lunch")
                    ),
                    ToolContext(
                        VAULT,
                        emptyList(),
                        "how much is left?",
                        null
                    )
                ).forModel
        )
    }
}
