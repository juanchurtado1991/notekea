package app.notekea.chat.presentation.view

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the action card shows of a note it will write: its lines as they read, without their Markdown marks. */
class DraftPreviewTest {
    // The review of 2026-12-20: the card read a link by a rule of its own, "[[Arepas|]]" showed as nothing.
    @Test
    fun `a draft's lines read without their marks, and links as they show`() {
        val draft = NoteDraft(
            path = RelativePath(value = "Recipes/Arepas.md"),
            text = "# Arepas ##\n> [!tip] Soak\n- See [[Arepas|]], [[Dough|the dough]] and [flour](a.md)\n" +
                "#breakfast **corn**"
        )

        assertEquals(
            expected = "Arepas\nSoak\n- See Arepas, the dough and flour\n#breakfast corn",
            actual = shownOf(step = ActionStep(kind = ActionKind.REWRITE_NOTE), draft = draft)
        )
    }
}
