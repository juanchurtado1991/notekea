package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownLineStripperTest {
    private val stripper = MarkdownLineStripper()

    @Test
    fun `block markers at the start of a line are removed`() {
        assertEquals(
            listOf(
                "Tomato plan",
                "Add tomatoes",
                "Buy flour",
                "Done",
                "Quoted",
                "Second step",
                "Ripe by July",
                "Folded",
                "Water the beds"
            ),
            listOf(
                "# Tomato plan",
                "- Add tomatoes",
                "  * [ ] Buy flour",
                "- [x] Done",
                "> Quoted",
                "2. Second step",
                "> [!summary] Ripe by July",
                "> [!tip]- Folded",
                "> - [ ] Water the beds"
            ).map { stripper.strip(it, emptyList()).text }
        )
    }

    @Test
    fun `links keep only what a reader sees, an alias instead of its target`() {
        assertEquals(
            "Notes in Tomato plan, see the coffee and the recipe or a photo.",
            stripper
                .strip(
                    "Notes in [[Tomato plan]], see [[Café con leche|the coffee]] and [the " +
                        "recipe](Recipes/Arepas.md) " +
                        "or ![a photo](photo.png).",
                    emptyList()
                ).text
        )
    }

    // Bug hunt S4: a parenthesis in the target ended the link, and the rest of the address stayed as text.
    @Test
    fun `a link whose target holds parentheses shows only its text`() {
        assertEquals(
            "Read Dune tonight.",
            stripper
                .strip(
                    "Read [Dune](https://en.wikipedia.org/wiki/Dune_(novel)#Plot) tonight.",
                    emptyList()
                ).text
        )
    }

    @Test
    fun `emphasis and code marks go, while snake_case, tags and code content stay`() {
        assertEquals(
            "2 cups of pre-cooked corn, so tasty, done, snake_case #recipe and **raw** code",
            stripper
                .strip(
                    "2 cups of **pre-cooked** corn, *so* _tasty_, ~~done~~, snake_case #recipe and `**raw** " +
                        "code`",
                    emptyList()
                ).text
        )
    }

    @Test
    fun `highlights move with the text they cover and vanish with removed syntax`() {
        val line = "- Planted **tomato** seedlings; notes in [[Tomato plan]]."
        val tomato = line.indexOf("tomato")
        val linked = line.indexOf("Tomato plan")
        val brackets = line.indexOf("[[")

        val plain = stripper.strip(
            line,
            listOf(tomato..tomato + 5, linked..linked + 5, brackets..brackets + 1)
        )

        assertEquals(
            "Planted tomato seedlings; notes in Tomato plan." to listOf("tomato", "Tomato"),
            plain.text to plain.ranges.map { plain.text.substring(it) }
        )
    }

    @Test
    fun `a comment is left out, also one cut before its end, and kept in code`() {
        val lines = listOf(
            "Knead it <!--source: rest--> well",
            "Knead it <!--source: re",
            "Write `<!-- this -->`"
        )

        assertEquals(
            listOf("Knead it well", "Knead it", "Write <!-- this -->"),
            lines.map { stripper.strip(it, emptyList()).text }
        )
    }

    @Test
    fun `an embed reads as its caption, or its file without one, never as its size`() {
        val lines = listOf(
            "![[a.png|The dough|300]]",
            "![[a.png|300]]",
            "| ![[a.png\\|300]] |",
            "![The dough|300x200](a.png)",
            "[[a|The dough|300]]"
        )

        assertEquals(
            listOf("The dough", "a.png", "a.png |", "The dough", "The dough|300"),
            lines.map { stripper.strip(it, emptyList()).text }
        )
    }
}
