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

// A busy machine (CI, several builds at once) indexes the Playground Vault in far more than a text's usual wait.
private const val INDEX_MILLIS = 60_000L

/** The Notekea a case drives, to set what its pickers answer. */
fun CaseScope.notekea(): CaseApp = CaseApps.of(folders.data)

/**
 * Quits Notekea as a person closing its window (the open note is saved first), runs [whileClosed] (another app
 * changing files meanwhile) and launches it again on the same data, waiting until the new one is up.
 */
fun CaseScope.relaunch(whileClosed: () -> Unit = {}) {
    awaitNewNotekea(
        CaseApps.quit(folders.data, whileClosed)
    )
}

/** Closes the window with [shortcut] (the open note is saved first) and waits until Notekea is up again. */
fun CaseScope.closeWindowWith(shortcut: Shortcut) {
    val quitting = notekea()
    press(shortcut)
    awaitNewNotekea(quitting)
}

private fun CaseScope.awaitNewNotekea(quitting: CaseApp) {
    // Quitting waits for the window's close guard, which gives each of its handlers a few seconds.
    ui.waitUntil(timeoutMillis = RELAUNCH_MILLIS) {
        runCatching {
            CaseApps.of(vaults = folders.data) !== quitting
        }.getOrDefault(false)
    }

    ui.waitForIdle()
}

/**
 * Opens the vault [name] of the case's data with Open folder…, the picker answering it, until [shownText] shows and,
 * unless [waitsForIndex] is false (a vault too large to index in a case's wait), its notes are ready to search: the
 * note's connections then show what they show for good, so a case meets the same window every run.
 */
fun CaseScope.openVault(name: String, shownText: String, waitsForIndex: Boolean = true) {
    notekea().folderPicker.nextPick = notekea().vaultPath(name)
    click(OPEN_FOLDER)

    // A loaded machine can take longer than a text's usual wait to read a whole vault.
    ui.waitUntil(timeoutMillis = INDEX_MILLIS) {
        ui.onAllNodes(hasText(shownText)).fetchSemanticsNodes().isNotEmpty()
    }

    expectText(shownText)
    if (waitsForIndex) awaitIndex()
}

/**
 * Leaves the open vault for the screen that picks one: the rail's Open another vault, then the dialog's own Open
 * another vault.
 */
fun CaseScope.leaveVault() {
    clickIcon(OPEN_ANOTHER_VAULT)
    expectText("Open another vault?")
    click(OPEN_ANOTHER_VAULT)
}

/** Waits for the index with [INDEX_MILLIS]: it runs the real model, which takes its time on a busy machine. */
private fun CaseScope.awaitIndex() {
    step("Expect “$INDEX_READY”")

    waitFor("expected to see \"$INDEX_READY\", it did not appear", INDEX_MILLIS) {
        ui.onAllNodes(hasText(INDEX_READY, true)).fetchSemanticsNodes().isNotEmpty()
    }
}

/** Opens the note [name] with the quick switcher (Mod+P) as a person who knows its name, until [shownText] shows. */
fun CaseScope.openNote(name: String, shownText: String) {
    openSwitcher()
    type(name)
    waitForResult(name)
    press(Key.Enter)
    expectText(shownText, true)
}

/** Opens the quick switcher with Mod+P, once it is there to type in: until then the keys go to the open note. */
fun CaseScope.openSwitcher() {
    press(Mod + Key.P)
    expectText(FIND_NOTE)
}

/** Waits until the open palette (the quick switcher, a picker) lists [name] among its results. */
fun CaseScope.waitForResult(name: String) {
    waitFor("expected the palette to list \"$name\", it did not") {
        ui.onAllNodes(paletteResult(name)).fetchSemanticsNodes().isNotEmpty()
    }
}

/** Waits until the open palette no longer lists [name]; the same name elsewhere in the window does not count. */
fun CaseScope.expectNoResult(name: String) {
    step("Expect no result “$name”")

    awaitNone(
        paletteResult(name),
        "expected the palette to stop listing \"$name\""
    )
}

/** Waits until the tree shows no row with [text]; the same name elsewhere (a tab, the note's foot) does not count. */
fun CaseScope.expectNotInTree(text: String) {
    step("Expect no “$text” in the tree")

    awaitNone(
        inTree(text),
        "expected \"$text\" to leave the tree, it stayed"
    )
}

private fun paletteResult(name: String): SemanticsMatcher = hasText(text = name) and !hasSetTextAction() and
    hasAnyAncestor(hasTestTag(TestTags.PALETTE_RESULTS))

private fun inTree(text: String): SemanticsMatcher = hasText(
    text = text
) and hasAnyAncestor(hasTestTag(TestTags.TREE))

private fun CaseScope.awaitNone(matcher: SemanticsMatcher, failure: String) {
    waitFor(failure) { ui.shownNodes(matcher).isEmpty() }
}

/** Waits until the folder at [path] of the case's data exists. */
fun CaseScope.expectFolder(path: String) {
    val folder = file(path)
    waitFor("expected the folder \"$path\", it does not exist") { Files.isDirectory(folder) }
}

/** The row of the sidebar's tree that shows [text], once it shows; the same name elsewhere is never taken for it. */
fun CaseScope.treeRow(text: String): SemanticsNodeInteraction {
    waitFor("expected the tree to show \"$text\", it did not") {
        ui.onAllNodes(inTree(text)).fetchSemanticsNodes().isNotEmpty()
    }

    return ui.onAllNodes(inTree(text)).onFirst()
}

/** Clicks the row of the tree that shows [text]. */
fun CaseScope.clickInTree(text: String) {
    treeRow(text).clickWhenStill()
}

/** Right-clicks the row of the tree that shows [text], for its menu. */
fun CaseScope.rightClickInTree(text: String) {
    treeRow(text = text).rightClickWhenStill()
}

/**
 * Waits for the name of a new note or folder to be ready to type, as a person sees it before pressing Enter: the file
 * is on disk a moment before its name is, and an Enter pressed in that moment goes to the tree.
 */
fun CaseScope.expectNaming() {
    ui.waitUntilAtLeastOneExists(
        isFocused() and hasSetTextAction(),
        NAMING_MILLIS
    )
}

/** Renames the tree's [name] to [newName] from its menu, as a person would, and confirms with Enter. */
fun CaseScope.renameInTree(name: String, newName: String) {
    rightClickInTree(name)
    clickUntilEditing(RENAME)
    type(newName)
    press(Key.Enter)
}

/**
 * Clicks the menu's [item] until a text field has the keyboard: on a busy machine a click as the menu opens may do
 * nothing, so while the item still shows, it is clicked again.
 */
private fun CaseScope.clickUntilEditing(item: String) {
    repeat(MENU_TRIES) {
        click(item)

        val isEditing = runCatching {
            ui.waitUntilAtLeastOneExists(
                isFocused() and hasSetTextAction(),
                MENU_MILLIS
            )
        }.isSuccess

        val isMenuOpen = ui.onAllNodes(hasText(item)).fetchSemanticsNodes().isNotEmpty()

        if (isEditing || !isMenuOpen) return
    }
}

/** The open note's text field. */
internal val noteField: SemanticsMatcher = hasSetTextAction() and hasContentDescription("Note text")

/** Scrolls the open note's page to [text], also of a note embedded in it, which is read after the page. */
internal fun CaseScope.scrollInNote(text: String, substring: Boolean = false) {
    scrollTo(text, substring, hasTestTag(TestTags.NOTE))
}

/** The note's text field, found by a part of its text. */
fun CaseScope.noteText(part: String): SemanticsNodeInteraction {
    expectText(part, true)

    return ui.onNode(
        hasSetTextAction() and hasText(part, true)
    )
}

/**
 * Puts the cursor at the start of the open note, so every block after the first shows as it reads: the block the
 * cursor is in shows its lines as written.
 */
fun CaseScope.cursorToNoteStart() {
    step("Put the cursor at the note's start")

    ui
        .onNode(noteField)
        .performTextInputSelection(TextRange(0))

    ui.waitForIdle()
}

/** Types [text] at the end of the open note whose text holds [part]. */
fun CaseScope.typeAtEnd(part: String, text: String) {
    val field = noteText(part)
    field.clickWhenStill()
    val length = field.editableText().length
    field.performTextInputSelection(TextRange(length))
    field.performTextInput(text)
}

/** The open note's title field, showing [name]. */
fun CaseScope.titleField(name: String): SemanticsNodeInteraction {
    expectText(name)
    return ui.onNode(hasSetTextAction() and hasText(name))
}

/** Waits until [texts] show on screen from top to bottom in that order (the first of each that is shown). */
fun CaseScope.expectOrderOnScreen(texts: List<String>) {
    texts.forEach { expectText(it) }
    expectOrderOf(texts) { hasText(it) }
}

/** Waits until the tree's rows [texts] are in that order from top to bottom. */
fun CaseScope.expectOrderInTree(texts: List<String>) {
    expectOrderOf(texts) { inTree(it) }
}

/** Waits until what [matcherOf] finds for each of [texts] is in that order from top to bottom. */
internal fun CaseScope.expectOrderOf(texts: List<String>, matcherOf: (String) -> SemanticsMatcher) {
    waitFor("expected ${texts.joinToString()} in that order") {
        // What is drawn anew can leave between being found and being measured: not yet.
        runCatching {
            val tops = texts.map { text ->
                val nodes = ui.nodes(matcherOf(text))
                (nodes.firstOrNull { it.isShown() } ?: nodes[0]).top()
            }

            tops == tops.sorted()
        }.getOrDefault(false)
    }
}

/** Waits until a text field holds the keyboard with exactly [line] selected (a note opened at a passage or a task). */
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

/** Clicks the last shown element that shows exactly [text]: the item of an open menu, below the rows that name it. */
fun CaseScope.clickLast(text: String) {
    expectText(text)
    ui.shownNodes(hasText(text)).last().clickWhenStill()
}
