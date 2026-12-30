package app.notekea.autotest

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.compose.ui.text.TextRange
import app.notekea.core.presentation.TestTags
import com.testbuddy.CaseScope
import com.testbuddy.Shortcut
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.isShown
import com.testbuddy.nodes
import com.testbuddy.shownNodes
import java.nio.file.Files

private const val INDEX_READY = "ready to search"
private const val OPEN_FOLDER = "Open folder…"
private const val OPEN_ANOTHER_VAULT = "Open another vault"
private const val FIND_NOTE = "Find a note by name or alias"
private const val RELAUNCH_MILLIS = 30_000L
private const val RENAME = "Rename"
private const val MENU_TRIES = 3
private const val NAMING_MILLIS = 5_000L
private const val MENU_MILLIS = 2_000L

private const val INDEX_MILLIS = 60_000L

fun CaseScope.notekea(): CaseApp = CaseApps.of(folders.data)

fun CaseScope.relaunch(whileClosed: () -> Unit = {}) {
    awaitNewNotekea(CaseApps.quit(folders.data, whileClosed))
}

fun CaseScope.closeWindowWith(shortcut: Shortcut) {
    val quitting = notekea()
    press(shortcut)
    awaitNewNotekea(quitting)
}

private fun CaseScope.awaitNewNotekea(quitting: CaseApp) {
    ui.waitUntil(timeoutMillis = RELAUNCH_MILLIS) {
        runCatching {
            CaseApps.of(vaults = folders.data) !== quitting
        }.getOrDefault(false)
    }

    ui.waitForIdle()
}

fun CaseScope.openVault(name: String, shownText: String, waitsForIndex: Boolean = true) {
    notekea().folderPicker.nextPick = notekea().vaultPath(name)
    click(OPEN_FOLDER)

    ui.waitUntil(timeoutMillis = INDEX_MILLIS) {
        ui.onAllNodes(hasText(shownText)).fetchSemanticsNodes().isNotEmpty()
    }

    expectText(shownText)
    if (waitsForIndex) awaitIndex()
}

fun CaseScope.leaveVault() {
    clickIcon(OPEN_ANOTHER_VAULT)
    expectText("Open another vault?")
    click(OPEN_ANOTHER_VAULT)
}

private fun CaseScope.awaitIndex() {
    step("Expect “$INDEX_READY”")

    waitFor("expected to see \"$INDEX_READY\", it did not appear", INDEX_MILLIS) {
        ui.onAllNodes(hasText(INDEX_READY, true)).fetchSemanticsNodes().isNotEmpty()
    }
}

fun CaseScope.openNote(name: String, shownText: String) {
    openSwitcher()
    type(name)
    waitForResult(name)
    press(Key.Enter)
    expectText(shownText, true)
}

fun CaseScope.openSwitcher() {
    press(Mod + Key.P)
    expectText(FIND_NOTE)
}

fun CaseScope.waitForResult(name: String) {
    waitFor("expected the palette to list \"$name\", it did not") {
        ui.onAllNodes(paletteResult(name)).fetchSemanticsNodes().isNotEmpty()
    }
}

fun CaseScope.expectNoResult(name: String) {
    step("Expect no result “$name”")

    awaitNone(paletteResult(name), "expected the palette to stop listing \"$name\"")
}

fun CaseScope.expectNotInTree(text: String) {
    step("Expect no “$text” in the tree")

    awaitNone(inTree(text), "expected \"$text\" to leave the tree, it stayed")
}

private fun paletteResult(name: String): SemanticsMatcher = hasText(text = name) and !hasSetTextAction() and
    hasAnyAncestor(hasTestTag(TestTags.PALETTE_RESULTS))

private fun inTree(text: String): SemanticsMatcher = hasText(text = text) and hasAnyAncestor(hasTestTag(TestTags.TREE))

private fun CaseScope.awaitNone(matcher: SemanticsMatcher, failure: String) {
    waitFor(failure) { ui.shownNodes(matcher).isEmpty() }
}

fun CaseScope.expectFolder(path: String) {
    val folder = file(path)
    waitFor("expected the folder \"$path\", it does not exist") { Files.isDirectory(folder) }
}

fun CaseScope.treeRow(text: String): SemanticsNodeInteraction {
    waitFor("expected the tree to show \"$text\", it did not") {
        ui.onAllNodes(inTree(text)).fetchSemanticsNodes().isNotEmpty()
    }

    return ui.onAllNodes(inTree(text)).onFirst()
}

fun CaseScope.clickInTree(text: String) {
    treeRow(text).clickWhenStill()
}

fun CaseScope.rightClickInTree(text: String) {
    treeRow(text = text).rightClickWhenStill()
}

/** A new file is on disk before its name is ready to type, and an earlier Enter goes to the tree. */
fun CaseScope.expectNaming() {
    ui.waitUntilAtLeastOneExists(isFocused() and hasSetTextAction(), NAMING_MILLIS)
}

fun CaseScope.renameInTree(name: String, newName: String) {
    rightClickInTree(name)
    clickUntilEditing(RENAME)
    type(newName)
    press(Key.Enter)
}

/** On a busy machine a click as the menu opens may do nothing, so it is clicked again. */
private fun CaseScope.clickUntilEditing(item: String) {
    repeat(MENU_TRIES) {
        click(item)

        val isEditing = runCatching {
            ui.waitUntilAtLeastOneExists(isFocused() and hasSetTextAction(), MENU_MILLIS)
        }.isSuccess

        val isMenuOpen = ui.onAllNodes(hasText(item)).fetchSemanticsNodes().isNotEmpty()

        if (isEditing || !isMenuOpen) return
    }
}

internal val noteField: SemanticsMatcher = hasSetTextAction() and hasContentDescription("Note text")

internal fun CaseScope.scrollInNote(text: String, substring: Boolean = false) {
    scrollTo(text, substring, hasTestTag(TestTags.NOTE))
}

fun CaseScope.noteText(part: String): SemanticsNodeInteraction {
    expectText(part, true)

    return ui.onNode(hasSetTextAction() and hasText(part, true))
}

/** The block the cursor is in shows its lines as written, so it is put at the note's start. */
fun CaseScope.cursorToNoteStart() {
    step("Put the cursor at the note's start")

    ui
        .onNode(noteField)
        .performTextInputSelection(TextRange(0))

    ui.waitForIdle()
}

fun CaseScope.typeAtEnd(part: String, text: String) {
    val field = noteText(part)
    field.clickWhenStill()
    val length = field.editableText().length
    field.performTextInputSelection(TextRange(length))
    field.performTextInput(text)
}

fun CaseScope.titleField(name: String): SemanticsNodeInteraction {
    expectText(name)
    return ui.onNode(hasSetTextAction() and hasText(name))
}

fun CaseScope.expectOrderOnScreen(texts: List<String>) {
    texts.forEach { expectText(it) }
    expectOrderOf(texts) { hasText(it) }
}

fun CaseScope.expectOrderInTree(texts: List<String>) {
    expectOrderOf(texts) { inTree(it) }
}

internal fun CaseScope.expectOrderOf(texts: List<String>, matcherOf: (String) -> SemanticsMatcher) {
    waitFor("expected ${texts.joinToString()} in that order") {
        // What is redrawn can leave between being found and measured: not yet.
        runCatching {
            val tops = texts.map { text ->
                val nodes = ui.nodes(matcherOf(text))
                (nodes.firstOrNull { it.isShown() } ?: nodes[0]).top()
            }

            tops == tops.sorted()
        }.getOrDefault(false)
    }
}

fun CaseScope.expectLineSelected(line: String) {
    val field = isFocused() and hasSetTextAction()

    ui.waitUntil(timeoutMillis = waitMillis) {
        ui
            .onAllNodes(matcher = field)
            .fetchSemanticsNodes()
            .any { node ->
                val text = node.config[SemanticsProperties.EditableText].text
                val selection = node.config[SemanticsProperties.TextSelectionRange]
                text.substring(selection.min, selection.max) == line
            }
    }
}

fun CaseScope.clickLast(text: String) {
    expectText(text)
    ui.shownNodes(hasText(text)).last().clickWhenStill()
}
