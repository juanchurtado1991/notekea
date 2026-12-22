package app.notekea.chat.presentation.view

import kotlin.test.Test
import kotlin.test.assertEquals

/** The words the card marks on a changed line (4.2, design B): only those that differ, in each line. */
class LineDiffTest {
    private fun marked(old: String, new: String): List<String> {
        val change = LineDiff.of(old, new)
        return listOf(old.substring(change.old), new.substring(change.new))
    }

    @Test
    fun `the words that differ are marked, and a word only added marks nothing in the old line`() {
        assertEquals(
            listOf(
                listOf("10:00", "16:00"),
                listOf("", "Cascais and"),
                listOf("", "(call)"),
                listOf("old line", "new words")
            ),
            listOf(
                marked("10:00 Interview with Ana", "16:00 Interview with Ana"),
                marked("| 3 | Sintra |", "| 3 | Cascais and Sintra |"),
                marked("Interview with Ana", "Interview with Ana (call)"),
                marked("old line", "new words")
            )
        )
    }
}
