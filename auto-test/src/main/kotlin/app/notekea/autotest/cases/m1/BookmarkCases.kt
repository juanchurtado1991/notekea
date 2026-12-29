package app.notekea.autotest.cases.m1

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import app.notekea.autotest.SmokeScenarios
import app.notekea.autotest.clickInTree
import app.notekea.autotest.clickLast
import app.notekea.autotest.expectNotInTree
import app.notekea.autotest.expectOrderOf
import app.notekea.autotest.leaveVault
import app.notekea.autotest.openVault
import app.notekea.autotest.relaunch
import app.notekea.autotest.rightClickInTree
import app.notekea.autotest.titleField
import app.notekea.autotest.top
import app.notekea.core.presentation.TestTags
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder
import com.testbuddy.shownNodes
import java.nio.file.Files
import java.nio.file.Path

private const val BOOKMARKS = "Bookmarks"
private const val PLATE = "Arepas plate.png"
private const val DRAG_STEPS = 10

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
        rightClickInTree("Recipes")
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
        bookmark(PLATE).clickWhenStill()

        expectText("Image · 480 × 240", true)

        expectText("Weekly menu.pdf")
        bookmark("Recipes").clickWhenStill()
        expectText("3 files")
        click(BOOKMARKS)
        expectNoBookmark(PLATE)
        click(BOOKMARKS)
        bookmark(PLATE)
    }
}

private fun SuiteBuilder.bookmarksReorder() {
    automated(
        "1.13-04",
        "Bookmarks are reordered by dragging, per vault, kept after a relaunch"
    ) {
        bookmarkFour()

        val welcomeTop = bookmark(WELCOME).top()

        val ideas = bookmark("Ideas")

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

        rightClickInTree("Recipes")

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
        rightClickInTree("Ideas")

        clickLast("Delete folder")
        expectText("Delete this folder?")
        clickLast("Delete folder")

        expectNoBookmark("Ideas")
        expectNotInTree("Ideas")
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

/** Opens the Playground Vault and bookmarks Welcome, Recipes, Arepas plate.png and Ideas. */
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
    press(Mod + Shift + Key.B)
    expectBookmarkOrder(listOf(WELCOME, "Recipes", PLATE, "Ideas"))
}

private fun CaseScope.bookmarkFromMenu(name: String) {
    rightClickInTree(name)
    click("Bookmark")
}

/** The bookmark [name], once its row shows. */
private fun CaseScope.bookmark(name: String): SemanticsNodeInteraction {
    waitFor("expected the bookmark \"$name\", there is none") { isBookmarked(name) }
    return ui.onAllNodes(inBookmarks(name)).onFirst()
}

/** The row [name] of the bookmarks: the tree below them shows the same names. */
private fun inBookmarks(name: String): SemanticsMatcher = hasText(name) and hasAnyAncestor(
    hasTestTag(TestTags.BOOKMARKS)
)

private fun CaseScope.isBookmarked(name: String): Boolean = ui.shownNodes(inBookmarks(name)).isNotEmpty()

private fun CaseScope.expectNoBookmark(name: String) {
    waitFor("expected no bookmark \"$name\", it stayed") { !isBookmarked(name) }
}

private fun CaseScope.expectBookmarkOrder(names: List<String>) {
    expectOrderOf(names) { inBookmarks(it) }
}

private fun snapshot(folder: Path): Set<String> = Files.walk(folder).use { paths ->
    paths
        .filter { Files.isRegularFile(it) }
        .map { "${folder.relativize(it)} ${Files.size(it)}" }
        .toList()
        .toSet()
}

private const val DRAG_MARGIN = -6f
