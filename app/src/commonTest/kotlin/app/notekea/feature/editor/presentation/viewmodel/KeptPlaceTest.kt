package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class KeptPlaceTest {
    @Test
    fun `what is held is found after any changes of the other lines when written once, and never in a wrong place`() {
        var found = 0
        var lost = 0

        repeat(SEEDS) { seed ->
            val random = Random(seed)
            val above = List(random.nextInt(MOST_LINES)) { LINES.random(random) }
            val below = List(random.nextInt(MOST_LINES)) { LINES.random(random) }
            val text = (above + LINE + below).joinToString("\n")
            val now = (changed(above, random) + LINE + changed(below, random)).joinToString("\n")
            val start = text.indexOf(LINE) + LINE.indexOf(HELD)
            val place = KeptPlace(text, TextRange(start, start + HELD.length), 0)
            place.follow(now)

            val at = now.indexOf(LINE) + LINE.indexOf(HELD)
            val isOnce = listOf(text, now).all { it.indexOf(HELD) == it.lastIndexOf(HELD) }
            val isLost = place.selection.collapsed && !isOnce
            if (isLost) lost++ else found++

            if (!isLost) {
                assertEquals(TextRange(at, at + HELD.length), place.selection, "seed $seed:\n$text\n->\n$now")
            }
        }

        assertEquals(listOf(true, true), listOf(found > 0, lost > 0))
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
        const val HELD = "[a site](https://example.com)"
        const val LINE = "See $HELD here."
        val LINES = listOf("", "", "---", "- [ ] buy", "Mix the flour.", "# Steps", "Also $HELD, again.")
    }
}
