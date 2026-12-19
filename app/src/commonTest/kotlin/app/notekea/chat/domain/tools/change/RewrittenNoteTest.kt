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
        kind = ActionKind.REWRITE_NOTE,
        fields = mapOf(ActionField.NOTE to note, ActionField.TEXT to text)
    )

    @Test
    fun `a note written again once more takes the earlier one's place, another note does not`() {
        val first = rewritten(note = RECIPE, text = TABLE)
        val again = rewritten(note = RECIPE, text = "A table with ingredient and quantity.")
        val other = rewritten(note = "Recipes/Arepas", text = TABLE)

        assertEquals(
            expected = listOf(first, null),
            actual = listOf(
                ChangeChecks.corrected(step = again, changes = listOf(first)),
                ChangeChecks.corrected(step = other, changes = listOf(first))
            )
        )
    }

    @Test
    fun `one note however written is one, a rewrite and an append of it stay two`() {
        val first = rewritten(note = RECIPE, text = TABLE)

        val appended = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(ActionField.NOTE to RECIPE, ActionField.TEXT to TABLE)
        )

        assertEquals(
            expected = listOf(first, first, null),
            actual = listOf(
                ChangeChecks.corrected(
                    step = rewritten(note = "arepas de queso", text = TABLE),
                    changes = listOf(first)
                ),
                ChangeChecks.corrected(
                    step = rewritten(note = "$RECIPE.md", text = TABLE),
                    changes = listOf(first)
                ),
                ChangeChecks.corrected(step = appended, changes = listOf(first))
            )
        )
    }

    private companion object {
        const val RECIPE = "Recipes/Arepas de queso"
        const val TABLE = "Format the ingredients into a table."
    }
}
