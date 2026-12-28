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
            RelativePath("Recipes/Arepas.md"),
            "# Arepas ##\n> [!tip] Soak\n- See [[Arepas|]], [[Dough|the dough]] and [flour](a.md)\n" +
                "#breakfast **corn**"
        )

        assertEquals(
            "Arepas\nSoak\n- See Arepas, the dough and flour\n#breakfast corn",
            shownOf(ActionStep(ActionKind.REWRITE_NOTE), draft)
        )
    }

    // The review of 2026-12-28: study cards were a count on the card, and a template's text was not shown at all.
    @Test
    fun `study cards and a template's text are shown whole, from their first line`() {
        val note = RelativePath("Biologie/Zelle.md")

        val cards = "\n\n## Flashcards\n\n#flashcards\n\nWas teilt sich?::Die Zelle <!--source: Sie teilt sich.-->\n"
        val made = ActionStep(ActionKind.MAKE_CARDS, listOf(note), text = cards)

        val template = "## Agenda\n- a\n- b\n- c\n- d\n"
        val filled = ActionStep(ActionKind.CREATE_NOTE, template = note, content = listOf(NoteDraft(note, template)))

        assertEquals(
            listOf("Flashcards\n#flashcards\nWas teilt sich?::Die Zelle", "Agenda\n- a\n- b\n- c\n- d"),
            listOf(made, filled).map { shownOf(it, draftsOf(it).single()) }
        )
    }
}
