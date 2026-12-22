package app.notekea.tree.domain

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** A vault's bookmarks: toggled, reordered, and following renames and deletions. */
class BookmarksTest {
    private val bookmarks = Bookmarks(
        listOf("Welcome.md", "Recipes", "Recipes/Arepas.md", "plate.png").map(::path)
    )

    @Test
    fun `a toggle adds at the end or removes, and a move puts a bookmark among the others`() {
        assertEquals(
            listOf(
                listOf("Welcome.md", "Recipes", "Recipes/Arepas.md", "plate.png", "Ideas.md"),
                listOf("Welcome.md", "Recipes/Arepas.md", "plate.png"),
                listOf("plate.png", "Welcome.md", "Recipes", "Recipes/Arepas.md"),
                listOf("Welcome.md", "Recipes", "Recipes/Arepas.md", "plate.png")
            ),
            listOf(
                bookmarks.toggled(path("Ideas.md")),
                bookmarks.toggled(path("Recipes")),
                bookmarks.moved(3, 0),
                bookmarks.moved(1, 9)
            ).map { it.paths.map(RelativePath::value) }
        )
    }

    @Test
    fun `a renamed folder takes the bookmarks inside it along, and a deleted one removes them`() {
        assertEquals(
            listOf(
                listOf("Welcome.md", "Cooking", "Cooking/Arepas.md", "plate.png"),
                listOf("Welcome.md", "plate.png"),
                listOf("Home.md", "Recipes", "Recipes/Arepas.md", "plate.png")
            ),
            listOf(
                bookmarks.renamed(path("Recipes"), path("Cooking")),
                bookmarks.deleted(path("Recipes")),
                bookmarks.renamed(path("Welcome.md"), path("Home.md"))
            ).map { it.paths.map(RelativePath::value) }
        )
    }

    private fun path(value: String): RelativePath = RelativePath(value)
}
