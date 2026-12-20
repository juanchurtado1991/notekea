package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class RelativePathTest {
    @Test
    fun `name, parent and display name come from the last segment`() {
        val note = RelativePath(value = "Projects/Garden/Tomato plan.md")

        assertEquals(
            expected = listOf("Tomato plan.md", "Tomato plan", "Projects/Garden"),
            actual = listOf(note.name, note.nameWithoutExtension, note.parent?.value)
        )
    }

    @Test
    fun `top-level entries live in the root and the root has no parent`() {
        assertEquals(
            expected = listOf(RelativePath.ROOT, null),
            actual = listOf(RelativePath(value = "Welcome.md").parent, RelativePath.ROOT.parent)
        )
    }

    @Test
    fun `the markdown extension is recognized in any case and kept for other files`() {
        val paths = listOf("Welcome.md", "README.MD", "shopping.txt", "md").map {
            RelativePath(value = it)
        }

        assertEquals(
            expected = listOf(true, true, false, false),
            actual = paths.map { it.isMarkdown }
        )

        assertEquals(
            expected = listOf("Welcome", "README", "shopping.txt", "md"),
            actual = paths.map { it.nameWithoutExtension }
        )
    }

    @Test
    fun `children are joined with a slash and the root adds no separator`() {
        assertEquals(
            expected = listOf("Journal", "Journal/2026-10-24.md"),
            actual = listOf(
                RelativePath.ROOT.child(name = "Journal").value,
                RelativePath(value = "Journal").child(name = "2026-10-24.md").value
            )
        )
    }

    @Test
    fun `a path is within a folder only through a whole segment`() {
        val folder = RelativePath(value = "Travel")

        assertEquals(
            expected = listOf(true, true, false, true),
            actual = listOf(
                RelativePath(value = "Travel").isWithin(folder = folder),
                RelativePath(value = "Travel/Lisbon trip.md").isWithin(folder = folder),
                RelativePath(value = "Travel plans.md").isWithin(folder = folder),
                RelativePath(value = "Travel plans.md").isWithin(folder = RelativePath.ROOT)
            )
        )
    }

    // The code review of 2026-11-13: a note the chat was asked to create at "../../x" was written outside the vault.
    @Test
    fun `a path that climbs, starts at the disk's root or names a drive is not inside the vault`() {
        val paths =
            listOf("Books/Dune.md", "", "../secrets.md", "Books/../../x.md", "/etc/hosts", "C:/x.md", "a\\..\\b")

        assertEquals(
            expected = listOf(true, true, false, false, false, false, false),
            actual = paths.map { RelativePath(value = it).isInside }
        )
    }

    // The charts review: a chart Obsidian or a sync wrote as `.CANVAS` opened as a plain file.
    @Test
    fun `a chart is told by its extension in any case`() {
        val paths = listOf("Flow.canvas", "Flows/Plan.CANVAS", "canvas.md", "Flow.canvas.md")

        assertEquals(
            expected = listOf(true, true, false, false),
            actual = paths.map { RelativePath(value = it).isChart }
        )
    }

    @Test
    fun `an entry's folder and top-level folder are the root at the top, and the root's are the root`() {
        val paths = listOf("Work/Projects/Plan.md", "Work/Plan.md", "Plan.md", "")

        assertEquals(
            expected = listOf("Work/Projects", "Work", "", ""),
            actual = paths.map { RelativePath(value = it).folder.value }
        )

        assertEquals(
            expected = listOf("Work", "Work", "", ""),
            actual = paths.map { RelativePath(value = it).topFolder.value }
        )
    }

    @Test
    fun `a path is hidden when any of its names starts with a dot`() {
        val paths =
            listOf(".obsidian", ".trash/Old.md", "Work/.git/HEAD", "Work/v1.2/Plan.md", "Plan.md", "")

        assertEquals(
            expected = listOf(true, true, true, false, false, false),
            actual = paths.map { RelativePath(value = it).isHidden }
        )
    }
}
