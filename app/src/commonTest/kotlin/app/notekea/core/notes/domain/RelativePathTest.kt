package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class RelativePathTest {
    @Test
    fun `name, parent and display name come from the last segment`() {
        val note = RelativePath("Projects/Garden/Tomato plan.md")

        assertEquals(
            listOf("Tomato plan.md", "Tomato plan", "Projects/Garden"),
            listOf(note.name, note.nameWithoutExtension, note.parent?.value)
        )
    }

    @Test
    fun `top-level entries live in the root and the root has no parent`() {
        assertEquals(
            listOf(RelativePath.ROOT, null),
            listOf(RelativePath("Welcome.md").parent, RelativePath.ROOT.parent)
        )
    }

    @Test
    fun `the markdown extension is recognized in any case and kept for other files`() {
        val paths = listOf("Welcome.md", "README.MD", "shopping.txt", "md").map {
            RelativePath(it)
        }

        assertEquals(
            listOf(true, true, false, false),
            paths.map { it.isMarkdown }
        )

        assertEquals(
            listOf("Welcome", "README", "shopping.txt", "md"),
            paths.map { it.nameWithoutExtension }
        )

        assertEquals(
            listOf("Work/Plan", "Work/Plan", "Work/plan.txt"),
            listOf("Work/Plan.md", "Work/Plan.MD", "Work/plan.txt").map { RelativePath(it).bare() }
        )
    }

    @Test
    fun `children are joined with a slash and the root adds no separator`() {
        assertEquals(
            listOf("Journal", "Journal/2026-10-24.md"),
            listOf(
                RelativePath.ROOT.child("Journal").value,
                RelativePath(value = "Journal").child("2026-10-24.md").value
            )
        )
    }

    @Test
    fun `a path is within a folder only through a whole segment`() {
        val folder = RelativePath("Travel")

        assertEquals(
            listOf(true, true, false, true),
            listOf(
                RelativePath(value = "Travel").isWithin(folder),
                RelativePath(value = "Travel/Lisbon trip.md").isWithin(folder),
                RelativePath(value = "Travel plans.md").isWithin(folder),
                RelativePath(value = "Travel plans.md").isWithin(RelativePath.ROOT)
            )
        )
    }

    // The code review of 2026-11-13: a note the chat was asked to create at "../../x" was written outside the vault.
    @Test
    fun `a path that climbs, starts at the disk's root or names a drive is not inside the vault`() {
        val paths =
            listOf("Books/Dune.md", "", "../secrets.md", "Books/../../x.md", "/etc/hosts", "C:/x.md", "a\\..\\b")

        assertEquals(
            listOf(true, true, false, false, false, false, false),
            paths.map { RelativePath(it).isInside }
        )
    }

    // The charts review: a chart Obsidian or a sync wrote as `.CANVAS` opened as a plain file.
    @Test
    fun `a chart is told by its extension in any case`() {
        val paths = listOf("Flow.canvas", "Flows/Plan.CANVAS", "canvas.md", "Flow.canvas.md")

        assertEquals(
            listOf(true, true, false, false),
            paths.map { RelativePath(it).isChart }
        )
    }

    @Test
    fun `an entry's folder and top-level folder are the root at the top, and the root's are the root`() {
        val paths = listOf("Work/Projects/Plan.md", "Work/Plan.md", "Plan.md", "")

        assertEquals(
            listOf("Work/Projects", "Work", "", ""),
            paths.map { RelativePath(it).folder.value }
        )

        assertEquals(
            listOf("Work", "Work", "", ""),
            paths.map { RelativePath(it).topFolder.value }
        )
    }

    @Test
    fun `a path is hidden when any of its names starts with a dot`() {
        val paths = listOf(".obsidian", ".trash/Old.md", "Work/.git/HEAD", "Work/v1.2/Plan.md", "Plan.md", "")

        assertEquals(
            listOf(true, true, true, false, false, false),
            paths.map { RelativePath(it).isHidden }
        )
    }

    // "Méxic" with its accent apart is a letter longer than the folder's name as it is typed.
    @Test
    fun `a path is inside a folder of the same name, however either is written, and is read from it on`() {
        val folder = RelativePath("trips/m\u00E9xico")

        val paths = listOf(
            "Trips/Me\u0301xico/Oaxaca/Plan.md",
            "trips/M\u00C9XICO",
            "Trips/Mexico/Plan.md",
            "Trips/a.md"
        )

        assertEquals(
            listOf("Oaxaca/Plan.md", "", null, null),
            paths.map { RelativePath(it).insideNamed(folder) }
        )

        assertEquals(paths, paths.map { RelativePath(it).insideNamed(RelativePath.ROOT) })
    }
}
