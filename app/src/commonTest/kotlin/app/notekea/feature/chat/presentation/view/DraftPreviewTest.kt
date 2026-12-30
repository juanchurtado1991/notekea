package app.notekea.feature.chat.presentation.view

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.writing.GoneLines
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
            textOf(ActionStep(ActionKind.REWRITE_NOTE), draft)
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
            listOf(made, filled).map { textOf(it, draftsOf(it).single()) }
        )
    }

    @Test
    fun `a line rewritten in its marks alone is shown as it was and as it will be`() {
        val old = "# Plan\n\nSee [the flat](a.md) now.\n\n**Pay** the rent.\n\n## Dates\n\nMay 3."
        val new = "# Plan\n\nSee [the flat](b.md) now.\n\nPay the rent.\n\n### Dates\n\nMay 3.\n\nMay **4**."
        val note = RelativePath("Plan.md")

        val step = ActionStep(ActionKind.REWRITE_NOTE, listOf(note), line = old, content = listOf(NoteDraft(note, new)))

        assertEquals(
            listOf(
                DraftLine("Plan"),
                DraftLine("See [the flat](a.md) now.", DraftLine.Change.REMOVED),
                DraftLine("See [the flat](b.md) now.", DraftLine.Change.ADDED),
                DraftLine("**Pay** the rent.", DraftLine.Change.REMOVED),
                DraftLine("Pay the rent.", DraftLine.Change.ADDED),
                DraftLine("## Dates", DraftLine.Change.REMOVED),
                DraftLine("### Dates", DraftLine.Change.ADDED),
                DraftLine("May 3."),
                DraftLine("May **4**.", DraftLine.Change.ADDED)
            ),
            shownOf(step, step.content.single())
        )
    }

    @Test
    fun `a rewrite shows each line gone in its place, one of two alike too, and what it writes anew`() {
        val old = "# Trip\n- Rope\n- Tent\n- Rope\n\nCall Ana on Monday.\nPay the rent."
        val new = "# Trip\n- Rope\n- Tent\n\nCall Ana on Tuesday.\nPay the rent.\n- Candles"

        assertEquals(
            listOf(
                DraftLine("Trip"),
                DraftLine("- Rope"),
                DraftLine("- Tent"),
                DraftLine("- Rope", DraftLine.Change.REMOVED),
                DraftLine("Call Ana on Monday.", DraftLine.Change.REMOVED),
                DraftLine("Call Ana on Tuesday.", DraftLine.Change.ADDED),
                DraftLine("Pay the rent."),
                DraftLine("- Candles", DraftLine.Change.ADDED)
            ),
            DraftLines.of(new, old)
        )
    }

    @Test
    fun `a line moved is taken out and put in, and only the one that is nowhere is told as lost`() {
        val old = "- Rope\n- Tent\n- Call Ana"
        val new = "- Tent\n- Rope"

        val removed = DraftLines.of(new, old).filter { it.change == DraftLine.Change.REMOVED }.map { it.text }

        assertEquals(
            listOf(listOf("- Rope", "- Call Ana"), listOf("Call Ana")),
            listOf(removed, GoneLines.of(new, old))
        )
    }

    @Test
    fun `a chart is shown as its lines say it, all of them`() {
        val script = "bar\nWalks **2025**\nJan: 3\nFeb: 4\nMar: 5\nApr: 6"
        val file = NoteDraft(RelativePath("Charts/Walks.chart"), "{}")
        val step = ActionStep(ActionKind.CREATE_CHART, text = script, content = listOf(file))
        assertEquals(script, textOf(step, draftsOf(step).single()))
    }

    private fun textOf(step: ActionStep, draft: NoteDraft): String = shownOf(step, draft).joinToString("\n") { it.text }
}
