package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class TallyScopeTest {
    private val home = RelativePath("Home.md")
    private val trip = RelativePath("Trip.md")

    private val store = FakeNoteContentStore().apply {
        texts[home] = "Plumber: 120\nPainting: 2 1/2 hours"
        texts[trip] = "Lunch: 45"
    }

    private val tally = TallyTool(NoteTextCache(store))

    private suspend fun said(items: String, how: String = "sum"): String = replyOf(
        tally,
        ToolContext(
            VAULT,
            listOf(home, trip).map { entry(it.value) },
            TurnTask("how much did the house cost?"),
            home,
            scope = setOf(home)
        ),
        "how" to how,
        "items" to items
    ).substringBefore(".")

    @Test
    fun `a figure written only outside the notes the question is asked of is refused`() = runTest {
        assertEquals(
            listOf("tally sum of 1: 120\nCounted:\n- 120: Plumber: 120", "tally: not worked out"),
            listOf(said("120 | Plumber"), said("45 | Lunch"))
        )
    }

    @Test
    fun `a whole number and its fraction are written as decimals too`() = runTest {
        assertEquals(
            listOf(true, true, false),
            listOf("2.5 | Painting", "2½ | Painting", "3.5 | Painting").map { said(it).startsWith("tally sum of 1") }
        )
    }

    @Test
    fun `a difference is of two figures, more are told to be worked out as one expression`() = runTest {
        assertEquals(
            true,
            "(a + b) - (c + d)" in replyOf(
                tally,
                ToolContext(
                    VAULT,
                    emptyList(),
                    TurnTask("how much is left?"),
                    null
                ),
                "how" to "difference",
                "items" to "120 | Plumber\n45 | Lunch\n45 | Lunch"
            )
        )
    }
}
