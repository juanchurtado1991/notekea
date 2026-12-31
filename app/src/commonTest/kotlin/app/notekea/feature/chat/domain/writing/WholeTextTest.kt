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
            "| Who | What |\n| Ana | Chairs. Ta" to "| Who | What |",
            "月曜日に出る。牛乳を" to "月曜日に出る。",
            "Ana brings the ch" to "Ana brings the ch"
        )

        assertEquals(ends.map { (_, whole) -> whole }, ends.map { (cut, _) -> WholeText.of(cut) })
    }
}
