package app.notekea.chat.domain.tool.change

import kotlin.test.Test
import kotlin.test.assertEquals

/** Text added under the one heading of the note the person's words name (held-out 20, 2026-12-17). */
class SectionNamedTest {
    @Test
    fun `text goes under the one heading the words name, in any language`() {
        val spanish = SectionNamed.headed(
            text = "llamar al banco",
            note = "# Semana\n\n## Pendientes\n- \n\n## Hecho\n- pagar la luz\n",
            said = "pendientes: llamar al banco"
        )

        val english = SectionNamed.headed(
            text = "go over the inspector panel",
            note = "# Sync\n\n## Agenda\n- \n\n## Decisions\n- \n",
            said = "Agenda: go over the inspector panel"
        )

        assertEquals(
            expected = listOf(
                "## Pendientes\nllamar al banco",
                "## Agenda\ngo over the inspector panel"
            ),
            actual = listOf(spanish, english)
        )
    }

    @Test
    fun `text stays as written when no heading, or more than one, is named`() {
        val note = "## Agenda\n- \n\n## Decisions\n- \n"
        val both = "agenda and decisions: go over the inspector panel"

        val unchanged = listOf(
            // Two headings named.
            Triple("go over the inspector panel", note, both),
            // None named, the heading's word only in the text given.
            Triple("review the decisions", note, "add: review the decisions"),
            // A heading the note writes twice.
            Triple("call Ana", "## Notes\n- \n\n## Notes\n- \n", "notes: call Ana")
        ).map { (text, written, said) ->
            SectionNamed.headed(text = text, note = written, said = said)
        }

        // Text with a heading of its own is placed by it; a word inside another is no heading's name.
        val headed = SectionNamed.headed(
            text = "## Decisions\nship it",
            note = note,
            said = "agenda: ship it"
        )

        val inside = SectionNamed.headed(text = "ship it", note = note, said = "agendas: ship it")

        assertEquals(
            expected = listOf(
                "go over the inspector panel",
                "review the decisions",
                "call Ana",
                "## Decisions\nship it",
                "ship it"
            ),
            actual = unchanged + headed + inside
        )
    }

    @Test
    fun `text for the section that runs to the note's end, as the title's does, gets no heading`() {
        val title = SectionNamed.headed(
            text = "- [ ] [[Slow Productivity]]",
            note = "# Reading list\n\n- [ ] [[Dune]]\n",
            said = "add Slow Productivity to my reading list"
        )

        val last = SectionNamed.headed(
            text = "ship it",
            note = "# Sync\n\n## Agenda\n- \n\n## Decisions\n- \n",
            said = "decisions: ship it"
        )

        assertEquals(
            expected = listOf("- [ ] [[Slow Productivity]]", "ship it"),
            actual = listOf(title, last)
        )
    }
}
