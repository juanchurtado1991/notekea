package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class KeptPlaceTest {
    @Test
    fun `what is held is found after any changes of the other lines, however many at once`() {
        repeat(SEEDS) { seed ->
            val random = Random(seed)
            val above = List(random.nextInt(MOST_LINES)) { LINES.random(random) }
            val below = List(random.nextInt(MOST_LINES)) { LINES.random(random) }
            val held = HELD.random(random)
            val line = "See $held here."
            val text = (above + line + below).joinToString("\n")
            val start = text.indexOf(held)
            val place = KeptPlace(text, TextRange(start, start + held.length), 0)

            repeat(2) {
                val now = (changed(above, random) + line + changed(below, random)).joinToString("\n")
                place.follow(now)
                val found = now.indexOf(held)
                assertEquals(TextRange(found, found + held.length), place.selection, "seed $seed:\n$text\n->\n$now")
            }
        }
    }

    @Test
    fun `a place with nothing held stays in its line, between changes above and below`() {
        val text = "one\ntwo\nthree\nfour"
        val place = KeptPlace(text, TextRange(text.indexOf("ree")), 0)
        val now = "ONE\nnew\ntwo\nthree\nFOUR"
        place.follow(now)

        assertEquals(TextRange(now.indexOf("ree")), place.selection)
    }

    @Test
    fun `what is held and was changed is no longer held`() {
        val text = "one\n[a](b)\nthree"
        val start = text.indexOf("[")
        val place = KeptPlace(text, TextRange(start, start + "[a](b)".length), 0)
        place.follow("ONE\n[a](c)\nTHREE")

        assertEquals(true, place.selection.collapsed)
    }

    private fun changed(lines: List<String>, random: Random): List<String> = lines.flatMap { line ->
        when (random.nextInt(4)) {
            0 -> emptyList()
            1 -> listOf(line, LINES.random(random))
            2 -> listOf(line + random.nextInt(9))
            else -> listOf(line)
        }
    }

    private companion object {
        const val SEEDS = 3_000
        const val MOST_LINES = 8
        val LINES = listOf("", "", "---", "- [ ] buy", "Mix the flour.", "# Steps", "```")
        val HELD = listOf("[a site](https://example.com)", "`code`\n\nand `more`")
    }
}
