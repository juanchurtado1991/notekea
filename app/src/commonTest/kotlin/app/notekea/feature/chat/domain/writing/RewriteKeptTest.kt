package app.notekea.feature.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

class RewriteKeptTest {
    @Test
    fun `a note wrapped in a fence of tildes or one with a language is unwrapped, one in two blocks is not`() {
        assertEquals(
            listOf("# Dune\n\nRead it.", "Read it.", "```\na\n```\nb\n```\nc\n```"),
            listOf(
                RewriteKept.unwrapped("~~~markdown\n# Dune\n\nRead it.\n~~~"),
                RewriteKept.unwrapped("```md\nRead it.\n```"),
                RewriteKept.unwrapped("```\na\n```\nb\n```\nc\n```")
            )
        )
    }
}
