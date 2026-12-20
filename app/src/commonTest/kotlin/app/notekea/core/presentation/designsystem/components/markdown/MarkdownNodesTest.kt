package app.notekea.core.presentation.designsystem.components.markdown

import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.CancellationToken
import org.intellij.markdown.parser.MarkdownParser
import kotlin.test.Test
import kotlin.test.assertEquals

/** The blank lines the rendered list keeps before a node, quoted ones too, read by LineMarks. */
class MarkdownNodesTest {
    private val parser = MarkdownParser(
        flavour = GFMFlavourDescriptor(),
        assertionsEnabled = false,
        cancellationToken = CancellationToken.NonCancellable
    )

    @Test
    fun `the blank lines before a list are counted in a quote too, never its own line nor a line of words`() {
        val contents =
            listOf("- b", "a\n\n- b", "a\n\n\n- b", "> a\n> - b", "> a\n>\n> - b", "> a\n> >\n>\n> - b")

        assertEquals(
            expected = listOf(0, 1, 2, 0, 1, 2),
            actual = contents.map { content ->
                val tree = parser.buildMarkdownTreeFromString(text = content as CharSequence)

                val list = nodesOf(
                    node = tree,
                    types = setOf(MarkdownElementTypes.UNORDERED_LIST)
                ).last()

                blankLinesBefore(node = list, content = content)
            }
        )
    }
}
