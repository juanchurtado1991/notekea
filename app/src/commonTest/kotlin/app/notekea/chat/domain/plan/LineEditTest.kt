package app.notekea.chat.domain.plan

import kotlin.test.Test
import kotlin.test.assertEquals

/** `change_line`'s line found by its words and written in place (4.2), the rest of the note as it was. */
class LineEditTest {
    @Test
    fun `a new line keeps the marks of the old one when it writes none of its own`() {
        assertEquals(
            expected = listOf(
                "- 16:00 Interview with Ana",
                "  - [x] call mom",
                "| 3 | Day trip to Cascais |",
                "## Friday"
            ),
            actual = listOf(
                LineEdit.written(
                    old = "- 10:00 Interview with Ana",
                    new = "16:00 Interview with Ana"
                ),
                LineEdit.written(old = "  - [ ] call mom", new = "- [x] call mom"),
                LineEdit.written(
                    old = "| 3 | Day trip to Sintra |",
                    new = " | 3 | Day trip to Cascais | "
                ),
                LineEdit.written(old = "## Thursday", new = "Friday")
            )
        )
    }

    @Test
    fun `the line its words mean is changed, never the frontmatter, and the note keeps its line endings`() {
        val note =
            "---\nslot: 10:00 Interview with Ana\n---\n# Day\r\n- 10:00 Interview with Ana\r\n- 12:00 Lunch\n"

        assertEquals(
            expected = "---\nslot: 10:00 Interview with Ana\n---\n# Day\r\n- 16:00 Interview with Ana\r\n" +
                "- 12:00 Lunch\n",
            actual = LineEdit.changed(
                text = note,
                old = "10:00 interview with Ana",
                new = "16:00 Interview with Ana"
            )
        )
    }

    @Test
    fun `no line, or several alike, is no change`() {
        val note = "# Calls\n- Call mom\n- Call dad\n- Call mom\n"

        assertEquals(
            expected = listOf(null, null, "# Calls\n- Call mom tonight\n- Call dad\n- Call mom\n"),
            actual = listOf(
                LineEdit.changed(text = note, old = "call", new = "x"),
                LineEdit.changed(text = note, old = "Lunch", new = "x"),
                // Identical lines are one: the first is changed, as changing either reads the same.
                LineEdit.changed(text = note, old = "Call mom", new = "Call mom tonight")
            )
        )
    }

    // The code review of 2026-12-01: lines told apart only by their task box were one, and the first was changed.
    @Test
    fun `lines told apart by their task box are not one, and the box written says which`() {
        val note = "# Calls\n- [x] Call mom\n- [ ] Call mom\n"

        assertEquals(
            expected = listOf(null, "# Calls\n- [x] Call mom\n- [ ] Call mom tonight\n"),
            actual = listOf(
                LineEdit.changed(text = note, old = "Call mom", new = "Call mom tonight"),
                LineEdit.changed(text = note, old = "- [ ] Call mom", new = "Call mom tonight")
            )
        )
    }

    // The code review of 2026-12-01: at Do it, a line the card's words only hold was changed in the card's place.
    @Test
    fun `at Do it the line still holds every word the card showed, never only some of them`() {
        val note = "# Shopping\n- Buy paint\n"

        assertEquals(
            expected = listOf(null, "# Shopping\n- Buy paint and brushes at noon\n"),
            actual = listOf(
                LineEdit.changed(
                    text = note,
                    old = "- Buy paint and brushes",
                    new = "- Buy paint and brushes at noon"
                ),
                LineEdit.changed(
                    text = note,
                    old = "Buy paint",
                    new = "- Buy paint and brushes at noon"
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
            expected = null,
            actual = LineEdit.changed(
                text = note,
                old = "Waiting: Nothing starts before the vendor confirms.",
                new = "Waiting: Nothing starts before June."
            )
        )
    }

    // "el huerto mejor lo dejo para otoño" (practice, 2026-12-16): the line's other sentence was taken out with it.
    @Test
    fun `a piece of a line is changed in its place, the rest kept, unless the new one writes it`() {
        val old = "- Water early. Harvest from late July."

        assertEquals(
            expected = listOf(
                "Water early. Harvest in autumn.",
                "Water early. Harvest in autumn.",
                "Harvest in autumn.",
                "Water late. Harvest from late July."
            ),
            actual = listOf(
                LineEdit.inPlaceOf(
                    part = "Harvest from late July.",
                    old = old,
                    new = "Harvest in autumn."
                ),
                LineEdit.inPlaceOf(
                    part = "Harvest from late July.",
                    old = old,
                    new = "Water early. Harvest in autumn."
                ),
                LineEdit.inPlaceOf(part = old, old = old, new = "Harvest in autumn."),
                LineEdit.inPlaceOf(part = "Water early", old = old, new = "Water late")
            )
        )
    }
}
