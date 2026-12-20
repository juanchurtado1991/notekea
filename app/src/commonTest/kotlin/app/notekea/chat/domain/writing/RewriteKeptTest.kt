package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** A note written again out of the one fence a small model may wrap it in. */
class RewriteKeptTest {
    // The code review of 2026-12-20 (X1): only a ``` fence with a word after it was taken off.
    @Test
    fun `a note wrapped in a fence of tildes or one with a language is unwrapped, one in two blocks is not`() {
        assertEquals(
            expected = listOf("# Dune\n\nRead it.", "Read it.", "```\na\n```\nb\n```\nc\n```"),
            actual = listOf(
                RewriteKept.unwrapped(text = "~~~markdown\n# Dune\n\nRead it.\n~~~"),
                RewriteKept.unwrapped(text = "```md\nRead it.\n```"),
                RewriteKept.unwrapped(text = "```\na\n```\nb\n```\nc\n```")
            )
        )
    }
}
