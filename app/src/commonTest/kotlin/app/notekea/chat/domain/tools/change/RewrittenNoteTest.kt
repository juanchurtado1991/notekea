package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The Mac's probe of 2026-12-08: rewrite_note called three times on one recipe, each asked a little differently; Do
 * it wrote the first and found the note changed for the second. A note written again once more takes the earlier
 * one's place; another note's is its own.
 */
class RewrittenNoteTest {
    private fun rewritten(note: String, text: String) = PlannedStep(
        ActionKind.REWRITE_NOTE,
        mapOf(ActionField.NOTE to note, ActionField.TEXT to text)
    )

    @Test
    fun `a note written again once more takes the earlier one's place, another note does not`() {
        val first = rewritten(RECIPE, TABLE)
        val again = rewritten(RECIPE, "A table with ingredient and quantity.")
        val other = rewritten("Recipes/Arepas", TABLE)

        assertEquals(
            listOf(first, null),
            listOf(
                ChangeChecks.corrected(again, listOf(first)),
                ChangeChecks.corrected(other, listOf(first))
            )
        )
    }

    @Test
    fun `one note however written is one, a rewrite and an append of it stay two`() {
        val first = rewritten(RECIPE, TABLE)

        val appended = PlannedStep(
            ActionKind.APPEND_TEXT,
            mapOf(ActionField.NOTE to RECIPE, ActionField.TEXT to TABLE)
        )

        assertEquals(
            listOf(first, first, null),
            listOf(
                ChangeChecks.corrected(
                    rewritten("arepas de queso", TABLE),
                    listOf(first)
                ),
                ChangeChecks.corrected(
                    rewritten("$RECIPE.md", TABLE),
                    listOf(first)
                ),
                ChangeChecks.corrected(appended, listOf(first))
            )
        )
    }

    private companion object {
        const val RECIPE = "Recipes/Arepas de queso"
        const val TABLE = "Format the ingredients into a table."
    }
}
