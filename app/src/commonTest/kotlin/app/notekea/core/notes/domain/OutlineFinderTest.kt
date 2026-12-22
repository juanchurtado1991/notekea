package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class OutlineFinderTest {
    private val finder = OutlineFinder()

    @Test
    fun `headings are found in order with their level, text as it reads and where their line starts`() {
        val text = "# Arepas\n\nIntro\n## **Dough** and [[Fillings|fillings]]\n### 1. Mix ###\n"

        assertEquals(
            listOf(
                OutlineHeading(1, "Arepas", 0, 0),
                OutlineHeading(2, "Dough and fillings", 16, 1),
                OutlineHeading(3, "1. Mix", 55, 2)
            ),
            finder.headings(text)
        )
    }

    @Test
    fun `a heading is one step deeper than the lower levels open above it, as in Obsidian`() {
        val text = "### Notes\n# Title\n### Skipped a level\n## Section\n#### Deep\n# Next"

        assertEquals(
            listOf(0, 0, 1, 1, 2, 0),
            finder.headings(text = text).map { it.depth }
        )
    }

    @Test
    fun `code blocks, tags, empty headings and seven marks are not headings`() {
        val text = "```\n# not a heading\n```\n#tag\n#\n## \n####### seven\n~~~~\n# still code\n~~~\n~~~~\n## After"

        assertEquals(
            listOf("After"),
            finder.headings(text = text).map { it.text }
        )
    }

    @Test
    fun `windows line endings are read like the others`() {
        assertEquals(
            listOf(
                OutlineHeading(2, "Dairy", 7, 0)
            ),
            finder.headings("Intro\r\n## Dairy\r\nCheese")
        )
    }
}
