package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import app.notekea.autotest.clickInTree
import app.notekea.autotest.noteText
import app.notekea.autotest.pressInWindow
import app.notekea.autotest.relaunch
import app.notekea.autotest.treeRow
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ShortcutModifier.Ctrl
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder
import com.testbuddy.isShown

private const val NESTED_NOTE = "Broken properties"
private const val PASTA_TEXT = "Add tomatoes"
private const val CAFE_TEXT = "Half strong coffee"
private const val WELCOME_TEXT = "This is a sample vault"

/** The cases of 1.11 about the tool rail, the sidebar's header and the tabs of one pane (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.tabCases() {
    toolRail()
    sidebarHeader()
    clicksOpenTabs()
    tabsBehind()
    closingTabs()
    tabShortcuts()
}

private fun SuiteBuilder.toolRail() {
    automated(
        "1.11-01",
        "The tool rail stays, and every icon works with the sidebar hidden"
    ) {
        openPlayground()

        listOf(
            "Files",
            "Search notes",
            "Today",
            "Side panel",
            "Open another vault",
            "Settings"
        ).forEach { expectIcon(it) }

        clickIcon("Minimize sidebar")
        expectNoText("Recipes")
        clickIcon("Search notes")
        expectText("Find a note by name or alias")
        press(Key.Escape)
        clickIcon("Files")
        expectText("Recipes")
    }
}

private fun SuiteBuilder.sidebarHeader() {
    automated(
        "1.11-02",
        "Expand all and Collapse all, and the open folders after a relaunch"
    ) {
        openPlayground()
        clickIcon("Expand all folders")
        expectText(NESTED_NOTE)
        clickIcon("Collapse all folders")
        expectNoText(NESTED_NOTE)
        clickIcon("Expand all folders")
        expectText(NESTED_NOTE)
        relaunch()
        expectText(NESTED_NOTE)
    }
}

private fun SuiteBuilder.clicksOpenTabs() {
    automated(
        "1.11-03",
        "Each click in the tree opens a tab, or goes to the open one"
    ) {
        openPlayground()

        clickInTree(WELCOME)
        clickInTree("Recipes")
        clickInTree("Arepas")
        clickInTree("Editor")
        clickInTree(WELCOME)

        listOf(WELCOME, "Arepas", "Editor").forEach { tab(it) }

        expectTabOrder(listOf(WELCOME, "Recipes", "Arepas", "Editor"))

        if (tabsShowing(name = WELCOME).size != 1) {
            throw CaseFailure("expected one Welcome tab")
        }
    }
}

private fun SuiteBuilder.tabsBehind() {
    automated(
        "1.11-04",
        "The middle button opens a tab behind the shown one; Mod+click only chooses the note"
    ) {
        openPlayground()
        clickInTree(WELCOME)
        expandInTree("Recipes")
        clickInTree(WELCOME)
        // Mod+click chooses several notes, as a file explorer does (2026-12-14): no tab.
        modClick(treeRow("Pasta e fagioli"))
        expectNoTab("Pasta e fagioli")
        middleClick(treeRow("Café con leche"))
        tab("Café con leche")
        expectShown(WELCOME_TEXT)
        expectNoText(PASTA_TEXT, true)
        expectNoText(CAFE_TEXT, true)
    }
}

private fun SuiteBuilder.closingTabs() {
    automated(
        "1.11-05",
        "Closing tabs with ✕, the middle button, Mod+W and Close other tabs"
    ) {
        openPlayground()

        clickInTree("Recipes")

        listOf("Arepas", "Café con leche", "Pasta e fagioli", WELCOME).forEach {
            clickInTree(it)
        }

        closeTabWithX("Arepas")
        expectNoTab("Arepas")
        middleClick(tab("Café con leche"))
        expectNoTab("Café con leche")
        pressInWindow(Mod + Key.W)
        expectNoTab(WELCOME)
        clickInTree("Arepas")
        rightClickTab("Arepas")
        click("Close other tabs")
        expectNoTab("Pasta e fagioli")
        pressInWindow(Mod + Key.W)
        expectText("No open tabs")

        listOf("Find a note", "New note", "Today’s note", "Search in notes").forEach {
            expectText(it)
        }
    }
}

private fun SuiteBuilder.tabShortcuts() {
    automated("1.11-06", "Ctrl+Tab and Mod+1…9 move between tabs, also while typing") {
        openPlayground()

        expandInTree("Recipes")

        listOf(WELCOME, "Arepas", "Café con leche", "Pasta e fagioli").forEach {
            clickInTree(it)
        }

        pressInWindow(Ctrl + Key.Tab)
        expectShown(WELCOME_TEXT)
        pressInWindow(Ctrl + Shift + Key.Tab)
        expectShown(PASTA_TEXT)
        pressInWindow(Mod + Key.Two)
        expectShown(AREPAS_FLOUR)
        pressInWindow(Mod + Key.Nine)
        expectShown(PASTA_TEXT)
        noteText(PASTA_TEXT).clickWhenStill()
        press(Ctrl + Key.Tab)
        expectShown(WELCOME_TEXT)
    }
}

private fun CaseScope.expectIcon(label: String) {
    ui.waitUntil(timeoutMillis = 10_000) {
        ui
            .onAllNodes(hasContentDescription(label))
            .fetchSemanticsNodes()
            .isNotEmpty()
    }
}

/** Waits until the open note shows [text]: the note's field holds it and is on screen. */
internal fun CaseScope.expectShown(text: String) {
    ui.waitUntil(timeoutMillis = 10_000) {
        val nodes = ui.onAllNodes(
            hasSetTextAction() and hasText(text, true)
        )

        val count = nodes.fetchSemanticsNodes().size

        (0 until count).any { nodes[it].isShown() }
    }
}
