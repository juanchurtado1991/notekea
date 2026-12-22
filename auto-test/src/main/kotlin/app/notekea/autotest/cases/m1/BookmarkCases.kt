package app.notekea.autotest.cases.m1

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.rightClick
import app.notekea.autotest.SmokeScenarios
import app.notekea.autotest.clickInTree
import app.notekea.autotest.clickLast
import app.notekea.autotest.leaveVault
import app.notekea.autotest.openVault
import app.notekea.autotest.pressInWindow
import app.notekea.autotest.relaunch
import app.notekea.autotest.titleField
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder
import com.testbuddy.isShown
import java.nio.file.Files
import java.nio.file.Path

private const val BOOKMARKS = "Bookmarks"
private const val PLATE = "Arepas plate.png"
private const val DRAG_STEPS = 10

/** The cases of 1.13, bookmarks (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.bookmarkCases() {
    starBookmarks()
    menuBookmarks()
    bookmarksOpen()
    bookmarksReorder()
    bookmarksFollow()
    missingBookmark()
    bookmarksStayOut()
}

private fun SuiteBuilder.starBookmarks() {
    automated(
        "1.13-01",
        "The star bookmarks the note, and a second click removes it"
    ) {
        openPlayground()
        clickInTree(WELCOME)
        clickIcon("Bookmark this note")
        expectText(BOOKMARKS)
        clickIcon("Remove the bookmark")
        expectNoText(BOOKMARKS)
        clickIcon("Bookmark this note")
        expectText(BOOKMARKS)
    }
}

private fun SuiteBuilder.menuBookmarks() {
    automated(
        "1.13-02",
        "Folders, files and the open note are bookmarked in that order"
    ) {
        bookmarkFour()
        expectBookmarkOrder(listOf(WELCOME, "Recipes", PLATE, "Ideas"))
        rightClickLowest("Recipes")
        expectText("Remove bookmark")
        press(Key.Escape)
    }
}

private fun SuiteBuilder.bookmarksOpen() {
    automated(
        "1.13-03",
        "A bookmark opens its file with its folders open, and the header folds the list"
    ) {
        bookmarkFour()
        clickIcon("Collapse all folders")
        highest(PLATE).clickWhenStill()

        expectText("Image · 480 × 240", true)

        expectText("Weekly menu.pdf")
        highest("Recipes").clickWhenStill()
        expectText("3 files")
        // The plate shows twice in the sidebar, as a bookmark and in the tree; folded, only the tree's is left.
        click(BOOKMARKS)

        ui.waitUntil(timeoutMillis = 10_000) {
            shownCount(name = PLATE) == 1
        }

        click(BOOKMARKS)

        ui.waitUntil(timeoutMillis = 10_000) {
            shownCount(name = PLATE) == 2
        }
    }
}

private fun SuiteBuilder.bookmarksReorder() {
    automated(
        "1.13-04",
        "Bookmarks are reordered by dragging, per vault, kept after a relaunch"
    ) {
        bookmarkFour()

        val welcomeTop = highest(WELCOME).fetchSemanticsNode().boundsInRoot.top

        val ideas = highest("Ideas")

        val dy = welcomeTop - ideas
            .fetchSemanticsNode()
            .boundsInRoot.center.y + DRAG_MARGIN

        ideas.performMouseInput {
            moveTo(center)
            press()

            repeat(DRAG_STEPS) {
                moveBy(
                    Offset(
                        0f,
                        dy / DRAG_STEPS
                    )
                )
            }

            release()
        }

        expectBookmarkOrder(listOf("Ideas", WELCOME, "Recipes", PLATE))
        relaunch()
        expectBookmarkOrder(listOf("Ideas", WELCOME, "Recipes", PLATE))
        leaveVault()

        openVault("Work Obsidian", "Projects")

        expectNoText(BOOKMARKS)
    }
}

private fun SuiteBuilder.bookmarksFollow() {
    automated("1.13-05", "Bookmarks follow renames and go with what is deleted") {
        bookmarkFour()

        rightClickLowest("Recipes")

        click("Rename")
        type("Cooking")
        press(Key.Enter)
        expectBookmarkOrder(listOf(WELCOME, "Cooking", PLATE, "Ideas"))
        clickInTree(WELCOME)

        titleField(name = WELCOME).apply {
            clickWhenStill()
            performTextReplacement("Start here")
        }

        titleField(name = "Start here").performKeyInput { pressKey(Key.Enter) }

        expectBookmarkOrder(listOf("Start here", "Cooking", PLATE, "Ideas"))

        // The tree's menu, not the Delete key: after renaming, the key could still reach the title on a slow runner.
        rightClickLowest("Ideas")

        clickLast("Delete folder")
        expectText("Delete this folder?")
        clickLast("Delete folder")

        ui.waitUntil(timeoutMillis = 10_000) {
            shownCount(name = "Ideas") == 0
        }

        expectBookmarkOrder(listOf("Start here", "Cooking", PLATE))
    }
}

private fun SuiteBuilder.missingBookmark() {
    automated(
        "1.13-06",
        "A bookmark of a deleted note is greyed out and can be removed"
    ) {
        openPlayground()
        clickInTree("Editor")
        clickInTree("Shared note")
        clickIcon("Bookmark this note")
        expectText(BOOKMARKS)
        relaunch { SmokeScenarios(folders.data, folders.data).deleteNote() }
        clickIcon("Remove: it is no longer in the vault")
        expectNoText(BOOKMARKS)
    }
}

private fun SuiteBuilder.bookmarksStayOut() {
    automated("1.13-07", "Bookmarks write nothing into the vault") {
        val before = snapshot(folders.data.resolve(PLAYGROUND))
        bookmarkFour()
        relaunch()
        expectText(BOOKMARKS)
        val after = snapshot(folders.data.resolve(PLAYGROUND))

        if (after != before) {
            throw CaseFailure(
                "expected the vault unchanged, ${after - before} changed"
            )
        }
    }
}

/** Opens the Playground Vault and bookmarks Welcome, Recipes, Arepas plate.png and Ideas, as 1.13-02 does. */
private fun CaseScope.bookmarkFour() {
    openPlayground()
    clickInTree(WELCOME)
    clickIcon("Bookmark this note")
    bookmarkFromMenu("Recipes")
    clickInTree("attachments")
    bookmarkFromMenu(PLATE)
    clickInTree("Ideas")
    // The shortcut bookmarks what is open: wait until the Ideas folder is, or it goes to the tab before.
    expectText("2 files")
    pressInWindow(Mod + Shift + Key.B)
    expectBookmarkOrder(listOf(WELCOME, "Recipes", PLATE, "Ideas"))
}

private fun CaseScope.bookmarkFromMenu(name: String) {
    rightClickLowest(name)
    click("Bookmark")
}

/** The bookmarks list sits above the tree, so a bookmark is the highest row showing its name, the tree's the lowest. */
private fun CaseScope.highest(name: String): SemanticsNodeInteraction = shown(name = name).minBy {
    it.top()
}

/**
 * Right-clicks the lowest row that shows [name]. The tree is drawn anew after a rename, and a row found just before
 * is then gone (macOS's runner failed 1.13-05 that way): the row is found again and clicked once more.
 */
private fun CaseScope.rightClickLowest(name: String) {
    val isClicked = runCatching {
        lowest(name = name).performMouseInput { this.rightClick() }
    }.isSuccess

    if (isClicked) return
    ui.waitForIdle()
    lowest(name = name).performMouseInput { this.rightClick() }
}

private fun CaseScope.lowest(name: String): SemanticsNodeInteraction = shown(name = name).maxBy {
    it.top()
}

// The tree is drawn anew after a rename, so its rows can be gone for a moment: this waits until they are back.
private fun CaseScope.shown(name: String): List<SemanticsNodeInteraction> {
    expectText(name)
    var rows = emptyList<SemanticsNodeInteraction>()

    ui.waitUntil(timeoutMillis = 10_000) {
        rows = shownNow(name)
        rows.isNotEmpty()
    }

    return rows
}

/**
 * What shows [name] in the sidebar. Only the sidebar's nodes are matched, so each one keeps its place among them
 * while the rest of the window changes: the same name in a tab or in Connections, which loads again after a rename,
 * moved the places and a row was looked for where none was left (1.13-05 failed that way on Linux and macOS).
 */
private fun inSidebar(name: String): SemanticsMatcher = hasText(text = name) and SemanticsMatcher("in the sidebar") {
    it.boundsInRoot.left < SIDEBAR_RIGHT
}

// No waiting inside: it runs within the waits of expectBookmarkOrder, which cannot hold other waits.
private fun CaseScope.shownNow(name: String): List<SemanticsNodeInteraction> {
    val nodes = ui.onAllNodes(inSidebar(name))
    val count = nodes.fetchSemanticsNodes().size

    return (0 until count)
        .map {
            nodes[it]
        }.filter { it.isShown() }
}

private fun CaseScope.shownCount(name: String): Int = shownNow(name).size

private fun CaseScope.expectBookmarkOrder(names: List<String>) {
    ui.waitUntil(timeoutMillis = 10_000) {
        // A row can leave between being found and being measured, while the sidebar is drawn anew: not yet.
        runCatching {
            val tops = names.map { name ->
                shownNow(name = name).minOfOrNull { it.top() } ?: Float.MAX_VALUE
            }

            tops.none { it == Float.MAX_VALUE } && tops == tops.sorted()
        }.getOrDefault(false)
    }
}

private fun SemanticsNodeInteraction.top(): Float = fetchSemanticsNode().boundsInRoot.top

private fun snapshot(folder: Path): Set<String> = Files.walk(folder).use { paths ->
    paths
        .filter { Files.isRegularFile(it) }
        .map { "${folder.relativize(it)} ${Files.size(it)}" }
        .toList()
        .toSet()
}

// The sidebar ends near x = 385; the tab strip starts right after it and holds the same names.
private const val SIDEBAR_RIGHT = 370f
private const val DRAG_MARGIN = -6f
