package app.notekea.feature.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

class WholeTextTest {
    @Test
    fun `a text cut anywhere ends at its last whole sentence, line or row`() {
        val ends = listOf(
            "Ana brings the chairs. Luis brings the ta" to "Ana brings the chairs.",
            "# Summary\n\nAna brings the chairs. Luis bri" to "# Summary\n\nAna brings the chairs.",
            "15. Ana brings the chairs\n16. **Lu" to "15. Ana brings the chairs",
            "15. Ana.\n16. Luis brings the table. He al" to "15. Ana.\n16. Luis brings the table.",
            "$HEAD\n| Ana | Chairs |\n| Luis | Tables. Ch" to "$HEAD\n| Ana | Chairs |",
            "月曜日に出る。牛乳を" to "月曜日に出る。",
            "Ana brings the ch" to "Ana brings the ch"
        )

        assertEquals(ends.map { (_, whole) -> whole }, ends.map { (cut, _) -> WholeText.of(cut) })
    }

    @Test
    fun `the last line stays where only headings or the head of a table are before it`() {
        val texts = listOf(
            "# Summary\n\nAna brings the chairs and Lu",
            "# Summary\n\n## Chairs\n- Ana brings the ch",
            "# Summary\n\n$HEAD\n| Ana | Cha"
        )

        assertEquals(texts, texts.map { WholeText.of(it) })
    }

    @Test
    fun `a sentence may end where the text does, but not at the point of a figure`() {
        val texts = listOf("Ana sits. Luis stands.", "Ana sits.\nIt costs 28.", "月曜日に出る。牛乳を買う。")
        assertEquals(listOf(texts[0], "Ana sits.", texts[2]), texts.map { WholeText.of(it) })
    }

    private companion object {
        const val HEAD = "| Who | What |\n| --- | --- |"
    }
}
