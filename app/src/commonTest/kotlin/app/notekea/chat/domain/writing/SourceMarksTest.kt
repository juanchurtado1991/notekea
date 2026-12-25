package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** The mark of a source: `[@2]`, in the ways a model writes it, and nothing a person writes. */
class SourceMarksTest {
    private val links = listOf("[[Soup]]", "[[Bread]]", "[[Rye]]")

    private fun linked(text: String): String = SourceMarks.linked(text) { links.getOrNull(it - 1) }

    @Test
    fun `one mark, several apart or together, and in brackets become their links`() {
        assertEquals(
            listOf(
                "Leeks [[Soup]].",
                "Leeks [[Soup]] [[Rye]]",
                "Leeks [[Soup]] [[Rye]], then",
                "Leeks ([[Soup]] [[Bread]]).",
                "(see [[Soup]])",
                "- Leeks\n[[Soup]] says",
                "| Leeks [[Soup]] | 2 |"
            ),
            listOf(
                "Leeks[@1] .",
                "Leeks [@1][@3]",
                "Leeks [@1, @3], then",
                "Leeks ([@1], [@2]).",
                "(see [@1])",
                "- Leeks\n[@1] says",
                "| Leeks [@1] | 2 |"
            ).map { linked(it) }
        )
    }

    @Test
    fun `a mark of no source goes with its space and brackets`() {
        assertEquals(
            listOf("Leeks.", "Leeks, then", "Leeks [[Soup]]", "- Leeks", "See .env"),
            listOf("Leeks [@9].", "Leeks ([@8][@9]), then", "Leeks [@9][@1]", "- [@7] Leeks", "See [@7] .env")
                .map { linked(it) }
        )
    }

    // Shown while it was written, and left in the note when the model ran out of room.
    @Test
    fun `a mark cut short at the end is not shown, and what a text of its own ends in is`() {
        val cut = listOf("Leeks [@", "Leeks [@1", "Leeks ([@1, ", "Leeks [@1, @2", "Leeks [@1][@")
        val own = listOf("Leeks [", "Ask [@ana", "- [", "Leeks [1", "a = @[@1, @2", "```\nrow [@1", "Leeks [@ and rye")

        assertEquals(
            listOf("Leeks", "Leeks", "Leeks", "Leeks", "Leeks [[Soup]]") + own,
            (cut + own).map { linked(it) }
        )
    }

    @Test
    fun `what a person writes in brackets is left to the letter`() {
        val own =
            "Boil [2] for 3 min , [[12]] [text][1] [1](https://a.example.org) arr[1] [^1] [@ana] ana@1.example\n" +
                "[1]: https://a.example.org"

        assertEquals(own, linked(own))
    }

    // The review of 2026-12-13: a task's date and a block id end their line; a link after them cuts them off.
    @Test
    fun `the link of a line goes before its task's date and its block id, wherever the mark is`() {
        assertEquals(
            listOf(
                "- [ ] Pick the leaves [[Soup]] 📅 2026-12-30",
                "Pick the leaves [[Soup]] ^tip",
                "Pick the leaves [[Soup]] ^tip",
                "- [ ] Pick them ([[Soup]] [[Rye]]) 📅 2026-12-30 ^tip\n- Dry them [[Rye]]",
                "Pick the leaves ^tip",
                "Sown on 2026-12-30 [[Soup]]"
            ),
            listOf(
                "- [ ] Pick the leaves 📅 2026-12-30 [@1]",
                "Pick the leaves ^tip [@1]",
                "Pick the leaves [@1] ^tip",
                "- [ ] Pick them 📅 2026-12-30 ^tip ([@1], [@3])\n- Dry them [@3]",
                "Pick the leaves ^tip [@9]",
                "Sown on 2026-12-30 [@1]"
            ).map { linked(it) }
        )
    }

    // The review of 2026-12-25: only the due date was known, and the link after any other field cut them all off.
    @Test
    fun `the link of a task goes before every field at its end, in any order`() {
        val fields = listOf(
            "🔁 every 2 weeks on Monday, Friday ⏫ 🛫 2026-12-01 ⏳ 2026-12-02 📅 2026-12-30 ^water",
            "📅 2026-12-30 🔁 every week when done",
            "🔽 ➕ 2026-12-01 #home 🆔 a-1 ⛔ b2, c3 🏁 delete",
            "❌ 2026-12-30 🔺\uFE0F"
        )

        assertEquals(
            fields.map { "- [ ] Water #garden [[Soup]] $it" },
            fields.map { linked("- [ ] Water #garden $it [@1]") }
        )
    }

    // The review of 2026-12-25: "r ^2 [@1] in all" lost its place, taken for a block id.
    @Test
    fun `what would end a line stays where it is written inside one`() {
        assertEquals(
            listOf(
                "The area is r ^2 [[Soup]] in all",
                "Sown 📅 2026-12-30 [[Soup]] or later",
                "Leaves [[Soup]] ^tip  "
            ),
            listOf(
                "The area is r ^2 [@1] in all",
                "Sown 📅 2026-12-30 [@1] or later",
                "Leaves ^tip [@1]  "
            ).map { linked(it) }
        )
    }

    // The review of 2026-12-25: past the last pipe it made a cell more, and the row was left out as one cut short.
    @Test
    fun `a mark after a table's row goes in its last cell`() {
        assertEquals(
            listOf("| Oven | 45 min [[Soup]] |\n| Pan | [[Rye|rye]] ([[Bread]]) |", "> | Oven | 45 [[Soup]] |  "),
            listOf("| Oven | 45 min | [@1]\n| Pan | [[Rye|rye]] | ([@2])", "> | Oven | 45 | [@1]  ").map { linked(it) }
        )
    }

    // The review of 2026-12-25: a model told to link writes the mark as a link's words, or in a note link's brackets.
    @Test
    fun `a mark written as a link is one link, the address beside it left out`() {
        assertEquals(
            listOf(
                "Leeks [[Soup]].",
                "Leeks [[Soup]] [[Bread]], then",
                "Leeks ([[Soup]]).",
                "Leeks [[Soup]]",
                "Leeks [[Soup]]",
                "Leeks.",
                "Leeks [[Soup]]"
            ),
            listOf(
                "Leeks [@1](https://x.org/a_(3)/2019).",
                "Leeks [[@1], [@2]], then",
                "Leeks ([@1](https://x.org/a)).",
                "Leeks [[@1]]",
                "Leeks [[@1]](https://x.org/a)",
                "Leeks [@9](https://x.org/a).",
                "Leeks [@1](https://x.or"
            ).map { linked(it) }
        )
    }

    // Main kept addresses in a block of code as they are; so are the marks, which some languages write.
    @Test
    fun `code is left to the letter, in a block, in a line or plain, and what is beside it is linked`() {
        val code = "```\nNSArray *a = @[@1, @2];\nrow [@1]\n```\n\n" +
            "Run `get [@1]` or `x[@9]`.\nNSArray *b = @[@1, @2, @3];"

        assertEquals(
            listOf(code, "Run `get [@1]` [[Soup]]", emptyList<Int>(), listOf(1)),
            listOf(
                linked(code),
                linked("Run `get [@1]` [@1]"),
                SourceMarks.numbersIn(code),
                SourceMarks.numbersIn("Run `get [@2]` [@1]")
            )
        )
    }
}
