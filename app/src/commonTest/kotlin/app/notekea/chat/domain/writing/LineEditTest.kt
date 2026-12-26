package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** `change_line`'s line is found by its words and written in place, the rest of the note as it was. */
class LineEditTest {
    @Test
    fun `a new line keeps the marks of the old one when it writes none of its own`() {
        assertEquals(
            listOf(
                "- 16:00 Interview with Ana",
                "  - [x] call mom",
                "| 3 | Day trip to Cascais |",
                "## Friday"
            ),
            listOf(
                LineEdit.written(
                    "- 10:00 Interview with Ana",
                    "16:00 Interview with Ana"
                ),
                LineEdit.written("  - [ ] call mom", "- [x] call mom"),
                LineEdit.written(
                    "| 3 | Day trip to Sintra |",
                    " | 3 | Day trip to Cascais | "
                ),
                LineEdit.written("## Thursday", "Friday")
            )
        )
    }

    @Test
    fun `the line its words mean is changed, never the frontmatter, and the note keeps its line endings`() {
        val note = "---\nslot: 10:00 Interview with Ana\n---\n# Day\r\n- 10:00 Interview with Ana\r\n- 12:00 Lunch\n"

        assertEquals(
            "---\nslot: 10:00 Interview with Ana\n---\n# Day\r\n- 16:00 Interview with Ana\r\n" +
                "- 12:00 Lunch\n",
            LineEdit.changed(
                note,
                "10:00 interview with Ana",
                "16:00 Interview with Ana"
            )
        )
    }

    @Test
    fun `no line, or several alike, is no change`() {
        val note = "# Calls\n- Call mom\n- Call dad\n- Call mom\n"

        assertEquals(
            listOf(null, null, null, "# Calls\n- Call mom\n- Call dad tonight\n- Call mom\n"),
            listOf(
                LineEdit.changed(note, "call", "x"),
                LineEdit.changed(note, "Lunch", "x"),
                // Identical lines are two places, and nothing says which (the review of 2026-12-25).
                LineEdit.changed(note, "Call mom", "Call mom tonight"),
                LineEdit.changed(note, "Call dad", "Call dad tonight")
            )
        )
    }

    // The code review of 2026-12-01: lines told apart only by their task box were one, and the first was changed.
    @Test
    fun `lines told apart by their task box are not one, and the box written says which`() {
        val note = "# Calls\n- [x] Call mom\n- [ ] Call mom\n"

        assertEquals(
            listOf(null, "# Calls\n- [x] Call mom\n- [ ] Call mom tonight\n"),
            listOf(
                LineEdit.changed(note, "Call mom", "Call mom tonight"),
                LineEdit.changed(note, "- [ ] Call mom", "Call mom tonight")
            )
        )
    }

    // The code review of 2026-12-01: at Do it, a line the card's words only hold was changed in the card's place.
    @Test
    fun `at Do it the line still holds every word the card showed, never only some of them`() {
        val note = "# Shopping\n- Buy paint\n"

        assertEquals(
            listOf(null, "# Shopping\n- Buy paint and brushes at noon\n"),
            listOf(
                LineEdit.changed(
                    note,
                    "- Buy paint and brushes",
                    "- Buy paint and brushes at noon"
                ),
                LineEdit.changed(
                    note,
                    "Buy paint",
                    "- Buy paint and brushes at noon"
                )
            )
        )
    }

    // The review of 2026-12-15: the model reads a callout as "Waiting: Nothing starts…". Named so, its line is not
    // found, and change_line shows the note's own lines, rather than the title written into the callout's text.
    @Test
    fun `a callout's line named with its title is not changed`() {
        val note = "> [!warning] Waiting\n> Nothing starts before the vendor confirms."

        assertEquals(
            null,
            LineEdit.changed(
                note,
                "Waiting: Nothing starts before the vendor confirms.",
                "Waiting: Nothing starts before June."
            )
        )
    }

    // "el huerto mejor lo dejo para otoño" (practice, 2026-12-16): the line's other sentence was taken out with it.
    @Test
    fun `a sentence of a line is changed in its place, any other piece only when the new one writes the rest`() {
        val garden = "- Water early. Harvest from late July."
        val lunch = "- 12:00 Lunch with Leo"

        val read = listOf(
            Triple("Harvest from late July.", garden, "Harvest in autumn."),
            Triple("Harvest from late July.", garden, "Water early. Harvest in autumn."),
            Triple(garden, garden, "Harvest in autumn."),
            Triple("Water early", garden, "Water late"),
            Triple("Lunch with Leo", lunch, "12:00 Lunch with Eva"),
            // The review of 2026-12-16: both times were kept, "12:00 13:00 Lunch with Leo".
            Triple("Lunch with Leo", lunch, "13:00 Lunch with Leo"),
            Triple("Budget", "- Budget: 300 €", "Budget: 400 €"),
            Triple("Salad", "| Tuesday | Beans | Salad |", "Arepas")
        ).map { (part, old, new) -> LineEdit.inPlaceOf(part, old, new) }

        assertEquals(
            listOf(
                "Water early. Harvest in autumn.",
                "Water early. Harvest in autumn.",
                "Harvest in autumn.",
                "Water late. Harvest from late July.",
                "12:00 Lunch with Eva",
                null,
                null,
                null
            ),
            read
        )
    }

    // The review of 2026-12-16: the line gone since the card, "Milk chocolate" was taken out for "Milk".
    @Test
    fun `only the very line the card showed is taken out, never one like it nor one of two`() {
        val texts = listOf("# A\n- Milk\n- Milk chocolate", "# A\n- Milk chocolate", "# A\n- Milk\n# B\n- Milk")

        assertEquals(
            listOf("# A\n- Milk chocolate", null, null),
            texts.map { LineEdit.removed(it, "- Milk") }
        )
    }

    @Test
    fun `the same line under two headings is changed and taken out under the one chosen`() {
        val text = "# A\n- Milk\n## B\n- Milk"

        assertEquals(
            listOf("# A\n- Milk\n## B\n- Oat milk", "# A\n- Milk\n## B", "# A\n## B\n- Milk"),
            listOf(
                LineEdit.changed(text, "- Milk", "Oat milk", "A › B"),
                LineEdit.removed(text, "- Milk", "A › B"),
                LineEdit.removed(text, "- Milk", "A")
            )
        )
    }

    // The review of 2026-12-25: with one copy left, the heading was ignored and the other day's line changed.
    @Test
    fun `a line gone from under its heading is not changed under another, nor one of two that nothing tells apart`() {
        val left = "- Leite\n# Segunda\n- Pão\n# Sexta\n- Ovos"

        assertEquals(
            List(4) { null },
            listOf(
                LineEdit.changed(left, "- Pão", "Pão integral", "Sexta"),
                LineEdit.removed(left, "- Pão", ""),
                LineEdit.done("# Segunda\n- [ ] Pão\n# Sexta\n- [x] Pão", "Pão", "Sexta"),
                LineEdit.changed("# Segunda\n- Pão\n# Sexta\n- Pão", "- Pão", "Pão integral")
            )
        )
    }

    @Test
    fun `a task is ticked once it is told which, and one in a block of code is none`() {
        val twice = "# Casa\n- [ ] Pão\n- [ ] Pão"

        assertEquals(
            listOf(null, "# Casa\n- [x] Pão\n- [ ] Pão", "```\n- [ ] Pão\n```\n- [x] Pão", null),
            listOf(
                LineEdit.done(twice, "Pão"),
                LineEdit.done(twice, "Pão", "Casa"),
                LineEdit.done("```\n- [ ] Pão\n```\n- [ ] Pão", "Pão"),
                LineEdit.done("```\n- [ ] Pão\n```", "Pão")
            )
        )
    }

    @Test
    fun `a task ticked since is not another that holds its words`() {
        assertEquals(null, LineEdit.done("- [x] Pão\n- [ ] Pão de queijo", "Pão"))
        assertEquals(null, LineEdit.done("- [x] Pão\n- [ ] Pão 📅 2026-12-28", "Pão"))
    }

    @Test
    fun `above the first heading is a place, and a heading renamed leaves the line written once`() {
        assertEquals(
            listOf("# A\n- Milk", "# Shops\n- Oat milk", null),
            listOf(
                LineEdit.removed("- Milk\n# A\n- Milk", "- Milk", ""),
                LineEdit.changed("# Shops\n- Milk", "- Milk", "Oat milk", "Shop"),
                LineEdit.changed("# Shops\n- Milk\n# B\n- Milk", "- Milk", "Oat milk", "Shop")
            )
        )
    }

    @Test
    fun `a line written since with other marks is taken out, never one of two nor one ticked since`() {
        val texts = listOf("# A\n- Milk\n- Milk chocolate", "- Milk\n\n* Milk", "- [x] Milk")

        assertEquals(
            listOf("# A\n- Milk chocolate", null, null),
            texts.map { LineEdit.removed(it, "Milk") }
        )
    }

    // The code review of 2026-12-11: "[x] Restock gloves" for "- [ ] Restock gloves" was "- [ ] [x] Restock gloves".
    @Test
    fun `a task box written alone takes the old line's box, its list mark kept`() {
        assertEquals(
            listOf("- [x] Restock gloves", "  1. [ ] Sweep"),
            listOf(
                LineEdit.written("- [ ] Restock gloves", "[x] Restock gloves"),
                LineEdit.written("  1. [x] Sweep", "[ ] Sweep")
            )
        )
    }
}
