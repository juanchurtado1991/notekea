package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.links.percentDecoded
import app.notekea.core.notes.domain.links.relativeTo
import app.notekea.core.notes.domain.links.resolvedFrom
import app.notekea.core.notes.domain.links.spacesEncoded
import kotlin.test.Test
import kotlin.test.assertEquals

class LinkPathsTest {
    @Test
    fun `percent runs decode as UTF-8 and everything else stays`() {
        assertEquals(
            listOf(
                "Café con leche.md",
                "100% sure.md",
                "Lisbon trip.md",
                "🍅 Tomatoes.md"
            ),
            listOf(
                "Caf%C3%A9%20con%20leche.md",
                "100% sure.md",
                "Lisbon%20trip.md",
                "🍅%20Tomatoes.md"
            ).map(::percentDecoded)
        )
    }

    @Test
    fun `targets resolve from a folder, climbing with dot dot but never above the vault`() {
        val garden = RelativePath("Projects/Garden")

        assertEquals(
            listOf(
                "Projects/Garden/Seeds.md",
                "Projects/Roadmap.md",
                "Recipes/Arepas.md",
                null
            ),
            listOf(
                "Seeds.md",
                "../Roadmap.md",
                "./../../Recipes/Arepas.md",
                "../../../Outside.md"
            ).map { resolvedFrom(garden, it)?.value }
        )
    }

    @Test
    fun `a path relative to a folder climbs only what is not shared`() {
        val garden = RelativePath("Projects/Garden")

        assertEquals(
            listOf(
                "Seeds.md",
                "../Roadmap.md",
                "../../Recipes/Arepas.md",
                "Recipes/Arepas.md"
            ),
            listOf(
                relativeTo(
                    garden,
                    RelativePath("Projects/Garden/Seeds.md")
                ),
                relativeTo(garden, RelativePath("Projects/Roadmap.md")),
                relativeTo(garden, RelativePath("Recipes/Arepas.md")),
                relativeTo(
                    RelativePath.ROOT,
                    RelativePath("Recipes/Arepas.md")
                )
            )
        )
    }

    @Test
    fun `only spaces are encoded, as Obsidian writes them`() {
        assertEquals(
            "Recipes/Café%20con%20leche.md",
            spacesEncoded("Recipes/Café con leche.md")
        )
    }
}
