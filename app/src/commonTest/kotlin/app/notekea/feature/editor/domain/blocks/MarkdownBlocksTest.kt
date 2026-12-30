package app.notekea.feature.editor.domain.blocks

import app.notekea.feature.editor.domain.editing.FormatAction
import app.notekea.feature.editor.domain.editing.MarkdownFormatter
import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownBlocksTest {
    private val formatter = MarkdownFormatter()

    @Test
    fun `a table or a divider inserted with a selection goes after it and keeps the selected text`() {
        val text = "Keep this"

        val results = listOf(FormatAction.Table(listOf("A"), 1, "Text"), FormatAction.Divider).map { action ->
            val edit = formatter.format(
                text,
                0,
                text.length,
                action
            )

            text.replaceRange(
                edit.start,
                edit.end,
                edit.replacement
            )
        }

        assertEquals(listOf("Keep this\n\n| A |\n| --- |\n| Text |\n", "Keep this\n\n---\n\n"), results)
    }
}
