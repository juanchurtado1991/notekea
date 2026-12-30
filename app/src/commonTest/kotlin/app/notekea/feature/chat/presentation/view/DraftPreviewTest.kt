package app.notekea.feature.chat.presentation.view

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.writing.NoteDraft
import kotlin.test.Test
import kotlin.test.assertEquals

class DraftPreviewTest {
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
