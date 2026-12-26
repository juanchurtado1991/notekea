package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.clickInTree
import app.notekea.autotest.expectFolder
import app.notekea.autotest.expectNaming
import app.notekea.autotest.expectNotInTree
import app.notekea.autotest.relaunch
import app.notekea.autotest.renameInTree
import app.notekea.autotest.rightClickInTree
import app.notekea.autotest.top
import app.notekea.autotest.treeRow
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.HostSystem
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.SuiteBuilder

private const val RECIPES = "Recipes"

/** The cases that browse the tree: opening, the keyboard, sorting and making notes. */
fun SuiteBuilder.treeCases() {
    treeOpensTabs()
    treeKeyboard()
    sortByDate()
    newNotesAndFolders()
    renameInTheTree()
    renameUpdatesLinks()
}

private fun SuiteBuilder.treeOpensTabs() {
    automated("1.4-01", "Clicking the tree opens notes and folders in tabs") {
        openPersonalNotes()

        // The names also show in tabs, the note's folder and its foot (Related, 2.4): the clicks go to the tree.
        clickInTree("Projects")
        clickInTree("Garden")
        clickInTree("Tomato plan")
        expectText("Three levels deep on purpose", true)
        clickInTree(RECIPES)
        clickInTree("Arepas")

        listOf("#recipe", "#venezuelan", "Arepa", "Corn cakes").forEach {
            expectText(it, true)
        }

        clickInTree(RECIPES)
        expectText("3 files")
    }
}

private fun SuiteBuilder.treeKeyboard() {
    automated("1.4-02", "The tree with the keyboard") {
        openPersonalNotes()
        clickInTree("Journal")
        treeRow("2026-10-21")
        press(Key.DirectionDown)
        pressOpen()
        expectText("Planted the last tomato seedlings", true)
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        // Related (2.4) may show the day as a card: only the tree must let it go.
        expectNotInTree("2026-10-21")
    }
}

private fun SuiteBuilder.sortByDate() {
    automated("1.4-03", "Sorting by date modified, remembered after a relaunch") {
        openPlayground()
        clickInTree(RECIPES)
        clickIcon("Sort notes: name")
        click("Date modified, newest first")
        expectOrder(listOf("Pasta e fagioli", "Arepas", "Café con leche"))
        relaunch()
        expectOrder(listOf("Pasta e fagioli", "Arepas", "Café con leche"))
        clickIcon("Sort notes: date modified")
        click("Name")
        expectOrder(listOf("Arepas", "Café con leche", "Pasta e fagioli"))
    }
}

private fun SuiteBuilder.newNotesAndFolders() {
    automated("1.4-04", "New notes and folders where they were asked for") {
        openPlayground()
        clickInTree(RECIPES)
        press(Mod + Key.N)
        expectFile("$PLAYGROUND/$RECIPES/Untitled.md")
        expectNaming()
        press(Key.Enter)
        rightClickInTree(RECIPES)
        expectText("New note from template")
        click("New folder")
        expectFolder("$PLAYGROUND/$RECIPES/Untitled folder")
        press(Key.Enter)
        rightClickInTree("Travel")
        click("New note")
        expectFile("$PLAYGROUND/Travel/Untitled.md")
    }
}

private fun SuiteBuilder.renameInTheTree() {
    automated("1.4-05", "Renaming in the tree, and names that cannot be used") {
        openPlayground()

        // Travel is opened first: the renames below reorder the tree while it lays out.
        clickInTree("Travel")
        expectText("Lisbon trip")
        // A folder keeps the keyboard in the tree when clicked (a note gives it to the editor), so F2 (Enter on
        // macOS) reaches the tree.
        clickInTree("Ideas")
        pressRename()
        type("Ideas and plans")
        press(Key.Enter)
        expectFolder("$PLAYGROUND/Ideas and plans")

        renameInTree(WELCOME, "Good morning")

        expectFile("$PLAYGROUND/Good morning.md")
        expectNoFile("$PLAYGROUND/Welcome.md")

        refusedName(
            "a/b",
            "Enter a name that is not too long and has no characters like / : * ? or quotes."
        )

        refusedName(
            ".hidden",
            "Names can’t start with a dot, or the note would be hidden."
        )

        refusedName(
            "Packing checklist",
            "There’s already something named Packing checklist"
        )

        press(Key.Escape)
        expectFile("$PLAYGROUND/Travel/Lisbon trip.md")
    }
}

private fun SuiteBuilder.renameUpdatesLinks() {
    automated("1.4-06", "Renaming a note updates the links to it") {
        openPlayground()

        clickInTree(RECIPES)

        renameInTree("Arepas", "Arepas reina")

        expectText("Links updated in 3 notes", true)

        listOf("Welcome.md", "Journal/2026-10-20.md", "Editor/Read mode.md").forEach {
            expectFile("$PLAYGROUND/$it", containing = "[[Arepas reina")
        }
    }
}

// Enter opens on Windows and Linux; on macOS it renames, as in Finder, and Cmd+Down opens.
private fun CaseScope.pressOpen() {
    if (system == HostSystem.MACOS) {
        press(Mod + Key.DirectionDown)
    } else {
        press(Key.Enter)
    }
}

private fun CaseScope.pressRename() {
    if (system == HostSystem.MACOS) press(Key.Enter) else press(Key.F2)
}

private fun CaseScope.refusedName(name: String, message: String) {
    renameInTree("Lisbon trip", name)
    expectText(message, true)
    press(Key.Escape)
}

/** Fails unless [texts] show from top to bottom in that order. */
internal fun CaseScope.expectOrder(texts: List<String>) {
    texts.forEach { expectText(it) }

    val tops = texts.map { text -> treeRow(text).top() }
    com.testbuddy.proof("  order read $texts $tops")

    if (tops != tops.sorted()) {
        com.testbuddy.proof("  ORDER wrong: $texts read at $tops, again ${texts.map { treeRow(it).top() }}")
        val menu = ui.onAllNodes(androidx.compose.ui.test.hasText("Date modified, newest first"))
        com.testbuddy.proof("  menu open: ${menu.fetchSemanticsNodes().size}")
        settle(3_000)
        com.testbuddy.proof("  ORDER 3 s later ${texts.map { treeRow(it).top() }}")
        throw CaseFailure("expected ${texts.joinToString()} in that order")
    }
}
