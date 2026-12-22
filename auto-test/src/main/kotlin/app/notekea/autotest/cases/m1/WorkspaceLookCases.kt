package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import app.notekea.autotest.clickInTree
import app.notekea.autotest.expectNoSidePanel
import app.notekea.autotest.expectNotInTree
import app.notekea.autotest.expectSidePanel
import app.notekea.autotest.noteText
import app.notekea.autotest.openNote
import app.notekea.autotest.pressInWindow
import app.notekea.autotest.relaunch
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.ShortcutModifier.Shift
import com.testbuddy.SuiteBuilder

private const val TASKS = "Tasks and callouts"
private const val TASKS_TEXT = "Buy corn flour"
private const val OUTLINE_LIST = "Headings of this note"
private const val WELCOME_TEXT = "This is a sample vault"

/** The cases of 1.14 about the side panel, the status bar and the zoom (`MVP_SMOKE_TEST.md`). */
fun SuiteBuilder.workspaceLookCases() {
    noteInfo()
    chatPanel()
    statusBar()
    zoom()
    workspaceDetails()
    workspaceLookManualCases()
}

private fun SuiteBuilder.noteInfo() {
    automated(
        "1.14-08",
        "The line under the title counts the note, follows its tasks, and the outline opens"
    ) {
        openPlaygroundNote(TASKS, TASKS_TEXT)
        expectText("236 words · 2 min read · 4 of 9 tasks done", true)
        firstTask("not checked").clickWhenStill()
        expectText("5 of 9 tasks done", true)
        expectFile("$PLAYGROUND/Editor/$TASKS.md", containing = "- [x] Buy corn flour\n")
        pressInWindow(Mod + Shift + Key.O)
        expectLabel(OUTLINE_LIST)
    }
}

private fun SuiteBuilder.chatPanel() {
    automated(
        "1.14-09",
        "The side panel holds only the chat, and Mod+L brings it back"
    ) {
        openPlaygroundNote(WELCOME, WELCOME_TEXT)
        expectSidePanel()
        expectNoText("Inspector")
        press(Mod + Shift + Key.Backslash)
        expectNoSidePanel()
        pressInWindow(Mod + Key.L)
        expectSidePanel()
    }
}

private fun SuiteBuilder.statusBar() {
    automated(
        "1.14-12",
        "The status bar shows where the note is, the cursor and the words"
    ) {
        openPlaygroundNote(TASKS, TASKS_TEXT)
        val field = noteText(TASKS_TEXT)
        val text = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        field.clickWhenStill()
        field.performTextInputSelection(TextRange(text.indexOf(TASKS_TEXT)))
        listOf("Editor", TASKS, "8:7", "236 words").forEach { expectText(it) }
        expectNoText("UTF-8")
        expectCursorShown()
        clickInTree("Recipes")
        expectText("Arepas")
        expectNoText("236 words")
    }
}

private fun SuiteBuilder.zoom() {
    automated("1.14-14", "Mod+= and Mod+- zoom the whole window, kept until Mod+0") {
        openPlaygroundNote(WELCOME, "This is a sample vault")
        repeat(3) { pressInWindow(Mod + Key.Equals) }
        pressInWindow(Mod + Key.Minus)
        expectText("120 %")
        relaunch()
        expectText("120 %")
        pressInWindow(Mod + Key.Zero)
        expectNoText("120 %")
        clickIcon("Settings")
        click("Shortcuts")
        listOf("Zoom in", "Zoom out", "Actual size").forEach { expectText(it) }
    }
}

private fun SuiteBuilder.workspaceDetails() {
    automated(
        "1.14-15",
        "The status bar's path and zoom act, and an empty editor offers what to do"
    ) {
        openPlaygroundNote("Formatting practice", "Weekend arepas")

        click("Editor")
        expectText("Broken properties")
        pressInWindow(Mod + Key.Backslash)
        expectNotInTree("Recipes")
        pressInWindow(Mod + Key.Equals)
        click("110 %")
        expectNoText("110 %")
        pressInWindow(Mod + Key.W)

        listOf("Find a note", "New note", "Today’s note", "Search in notes").forEach {
            expectText(it)
        }

        click("Find a note")
        expectText("Find a note by name or alias")
    }
}

private fun CaseScope.firstTask(state: String) = ui.onAllNodes(
    matcher = hasContentDescription(value = "Task") and hasStateDescription(state)
)[0]

/** Fails unless the status bar shows the cursor's line:column. */
private fun CaseScope.expectCursorShown() {
    val cursor = SemanticsMatcher("a line:column") { node ->
        node
            .config
            .getOrElseNullable(SemanticsProperties.Text) { null }
            ?.any { CURSOR.matches(it.text) } == true
    }

    val holds = runCatching {
        ui.waitUntil(timeoutMillis = 10_000) {
            ui.onAllNodes(cursor).fetchSemanticsNodes().isNotEmpty()
        }
    }.isSuccess

    if (!holds) throw CaseFailure("expected the status bar to show the cursor")
}

private val CURSOR = Regex("\\d+:\\d+")
