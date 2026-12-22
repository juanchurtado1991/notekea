package app.notekea.shell.domain

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

class WorkspaceTest {
    private val arepas = RelativePath("Recipes/Arepas.md")
    private val welcome = RelativePath("Welcome.md")
    private val plate = RelativePath("attachments/plate.png")
    private val today = RelativePath("Journal/2026-10-27.md")

    @Test
    fun `opening beside puts the note in a second pane, or the other one, and an open note goes to its tab`() {
        val single = Workspace.EMPTY.open(arepas)
        val beside = single.openBeside(welcome)
        val back = beside.focus(pane = 0).openBeside(plate)
        val again = back.openBeside(arepas)

        assertEquals(
            listOf(
                listOf(
                    EditorPane(listOf(arepas), 0),
                    EditorPane(listOf(welcome), 0)
                ) to
                    1,
                listOf(
                    EditorPane(listOf(arepas), 0),
                    EditorPane(
                        listOf(welcome, plate),
                        1
                    )
                ) to
                    1,
                listOf(
                    EditorPane(listOf(arepas), 0),
                    EditorPane(
                        listOf(welcome, plate),
                        1
                    )
                ) to
                    0
            ),
            listOf(beside, back, again).map {
                it.panes to it.activePane
            }
        )
    }

    @Test
    fun `comparing shows both notes, whether one pane holds them, each has one or neither is open`() {
        val together = Workspace.EMPTY.open(arepas).open(welcome)
        val rightPane = together
            .open(today)
            .openBeside(plate)
            .move(arepas, 1, 0)
            .move(welcome, 1, 0)
        val apart = Workspace.EMPTY.open(arepas).openBeside(welcome)

        assertEquals(
            List(4) { setOf(arepas, welcome) },
            listOf(together, rightPane, apart, Workspace.EMPTY).map { workspace ->
                workspace
                    .compare(arepas, welcome)
                    .panes
                    .map { it.activePath }
                    .toSet()
            }
        )
    }

    @Test
    fun `opening adds a tab after the active one and shows it, an open file goes to its tab, a background one waits`() {
        val opened = Workspace.EMPTY
            .open(path = arepas)
            .open(path = welcome)
            .select(pane = 0, tab = 0)
            .open(plate)

        val again = opened.open(welcome)

        val background = again.open(today, true)

        assertEquals(
            listOf(
                EditorPane(
                    listOf(arepas, plate, welcome),
                    1
                ),
                EditorPane(
                    listOf(arepas, plate, welcome),
                    2
                ),
                EditorPane(
                    listOf(arepas, plate, welcome, today),
                    2
                )
            ),
            listOf(opened, again, background).map { it.panes.single() }
        )
    }

    @Test
    fun `closing shows the tab to the right, or to the left at the end, and close others keeps one`() {
        val three = Workspace.EMPTY
            .open(path = arepas)
            .open(path = welcome)
            .open(plate)

        assertEquals(
            listOf(
                EditorPane(
                    listOf(arepas, plate),
                    1
                ),
                EditorPane(
                    listOf(arepas, welcome),
                    1
                ),
                EditorPane(
                    listOf(welcome, plate),
                    1
                ),
                EditorPane(listOf(welcome), 0),
                EditorPane()
            ),
            listOf(
                three.select(pane = 0, tab = 1).close(0, 1),
                three.close(0, 2),
                three.close(0, 0),
                three.closeOthers(0, 1),
                Workspace.EMPTY.open(path = arepas).close(0, 0)
            ).map { it.panes.single() }
        )
    }

    @Test
    fun `tabs cycle around both ends, and Mod 1 to 8 jump to theirs while 9 is the last`() {
        val three = Workspace.EMPTY
            .open(path = arepas)
            .open(path = welcome)
            .open(plate)

        assertEquals(
            listOf(0, 1, 0, 2, 2),
            listOf(
                three.cycle(1),
                three.cycle(-1),
                three.jump(1),
                three.jump(9),
                three.jump(5)
            ).map { it.panes.single().active }
        )
    }

    @Test
    fun `split right moves the active tab to a new pane on the right, and a second split does nothing`() {
        val split = Workspace.EMPTY
            .open(path = arepas)
            .open(welcome)
            .splitRight()

        assertEquals(
            Workspace(
                listOf(
                    EditorPane(listOf(arepas), 0),
                    EditorPane(listOf(welcome), 0)
                ),
                1
            ),
            split
        )

        assertEquals(
            split,
            split.splitRight()
        )
    }

    @Test
    fun `a tab dragged to the other pane lands where it is dropped, and a pane left empty closes`() {
        val split = Workspace.EMPTY
            .open(path = arepas)
            .open(welcome)
            .splitRight()

        val moved = split.open(path = plate).move(arepas, 1, 1)

        val emptied = split.move(welcome, 0, 0)

        assertEquals(
            Workspace(
                listOf(
                    EditorPane(
                        listOf(welcome, arepas, plate),
                        1
                    )
                ),
                0
            ),
            moved
        )

        assertEquals(
            Workspace(
                listOf(
                    EditorPane(
                        listOf(welcome, arepas),
                        0
                    )
                ),
                0
            ),
            emptied
        )
    }

    @Test
    fun `a file opens in one tab only, even from the other pane, and closing the right pane's last tab merges`() {
        val split = Workspace.EMPTY
            .open(path = arepas)
            .open(path = welcome)
            .splitRight()
            .focus(0)

        val reopened = split.open(welcome)

        val closed = split.close(1, 0)

        assertEquals(
            1 to Workspace(
                listOf(
                    EditorPane(listOf(arepas), 0)
                ),
                0
            ),
            reopened.activePane to closed
        )
    }

    @Test
    fun `renames and moves follow the tabs, folders included, and deleted files close theirs`() {
        val workspace = Workspace.EMPTY
            .open(path = arepas)
            .open(path = welcome)
            .open(plate)

        val renamed = workspace.renamed(
            RelativePath("Recipes"),
            RelativePath("Food")
        )

        val deleted = workspace.without(RelativePath("attachments"))
        val missing = workspace.keepingOnly(setOf(welcome))

        assertEquals(
            listOf(
                listOf("Food/Arepas.md", "Welcome.md", "attachments/plate.png"),
                listOf("Recipes/Arepas.md", "Welcome.md"),
                listOf("Welcome.md")
            ),
            listOf(renamed, deleted, missing).map {
                it.panes
                    .single()
                    .tabs
                    .map { tab -> tab.value }
            }
        )
    }
}
