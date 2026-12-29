package app.notekea.chat.domain

import app.notekea.chat.domain.answer.SumsChecked
import app.notekea.chat.domain.finish.AnswerFacts
import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.domain.tools.reading.TextOutline
import app.notekea.chat.domain.writing.PageSources
import app.notekea.chat.domain.writing.ReadPage
import kotlin.test.Test
import kotlin.test.assertEquals

/** A text of the person's, of a page or of the model with no space or no end for long is read as a short one is. */
class LongTextTest {
    @Test
    fun `numbers in a row are read however many they are`() {
        val figures = "1" + ",5".repeat(NUMBERS)

        assertEquals(
            listOf(emptyList(), emptyList(), emptyList<String>()),
            listOf(
                SumsChecked.totalsIn("$figures = 3"),
                SumsChecked.totalsIn("3 ($figures)"),
                AnswerFacts.lost("450", emptyList(), "1" + ",5".repeat(LONG), "")
            )
        )
    }

    @Test
    fun `a sum is read however many numbers it adds`() {
        val terms = "1" + " + 1".repeat(NUMBERS)
        val total = "${NUMBERS + 1}"
        assertEquals(listOf(total), SumsChecked.totalsIn("$terms = $total"))
    }

    @Test
    fun `names and words joined together are read however many they are`() {
        assertEquals(
            listOf<Any?>(setOf("a" + "-b".repeat(LONG)), 1),
            listOf(
                FrameWords.compoundsOf("a" + "-b".repeat(LONG)),
                TextOutline.wordsIn("a" + "-b".repeat(LONG))
            )
        )
    }

    @Test
    fun `a site is read however many parts it has`() {
        val page = ReadPage("https://fao.org/a", "Rice")

        assertEquals(
            listOf<Any?>(SourceTrust.Trust.TRUSTED, "# T\n\n## Sources\n- $SITE"),
            listOf(
                SourceTrust(listOf("*.edu"), emptyList()).of("a" + ".b".repeat(LONG) + ".edu"),
                PageSources.listed("# T\n\n## Sources\n- $SITE", listOf(page), "rice").removeSuffix(LISTED)
            )
        )
    }

    private companion object {
        const val LONG = 100_000
        const val NUMBERS = 5_000
        val SITE = "a" + ".b".repeat(LONG) + " fao.org"
        const val LISTED = "\n- [Rice](https://fao.org/a)"
    }
}
