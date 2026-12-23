package app.notekea.chat.domain

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.answer.SumsChecked
import app.notekea.chat.domain.finish.AnswerFacts
import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.sources.Countries
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.domain.tools.change.ChangeChecks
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
            listOf<Any>("$figures = 3", "3 ($figures)", emptyList<String>()),
            listOf(
                SumsChecked.corrected("$figures = 3"),
                SumsChecked.corrected("3 ($figures)"),
                AnswerFacts.lost("450", emptyList(), "1" + ",5".repeat(LONG))
            )
        )
    }

    @Test
    fun `a sum is done again however many numbers it adds`() {
        val terms = "1" + " + 1".repeat(NUMBERS)
        assertEquals("$terms = ${NUMBERS + 1}", SumsChecked.corrected("$terms = 3"))
    }

    @Test
    fun `names and words joined together are read however many they are`() {
        val label = "one" + " two".repeat(LONG)
        val step = PlannedStep(ActionKind.APPEND_TEXT, mapOf(ActionField.TEXT to "$label: x"))

        assertEquals(
            listOf<Any?>(setOf("a" + "-b".repeat(LONG)), LONG + 1, 1, label),
            listOf(
                FrameWords.compoundsOf("a" + "-b".repeat(LONG)),
                FrameWords.fullNamesOf("Ana" + " Cruz".repeat(LONG)).single().size,
                TextOutline.wordsIn("a" + "-b".repeat(LONG)),
                ChangeChecks.startOf(step)
            )
        )
    }

    @Test
    fun `an address and a site are read however many parts they have`() {
        val parts = ", x".repeat(LONG)
        val page = ReadPage("https://fao.org/a", "Rice")

        assertEquals(
            listOf<Any?>("CO", "CL", SourceTrust.Trust.TRUSTED, "# T\n\n## Sources\n- $SITE"),
            listOf(
                Countries.codeIn("Armenia$parts, Colombia"),
                Countries.codeIn("in Valpo$parts, Chile"),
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
