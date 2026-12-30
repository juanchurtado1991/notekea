package com.testbuddy

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.withKeysDown
import androidx.compose.ui.text.TextLayoutResult
import java.nio.file.Files
import java.nio.file.Path
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

@TestBuddyDsl
public class CaseScope internal constructor(
    public val ui: ComposeUiTest,
    public val folders: CaseFolders,
    public val system: HostSystem,
    public val waitMillis: Long,
    private val onStep: (String) -> Unit = {}
) {
    public fun step(description: String) {
        onStep(description)
    }

    private val files = CaseFiles(folders, { holdsInTime(condition = it) })

    public fun click(text: String, substring: Boolean = false) {
        step("Click “$text”")

        awaitText(text, substring)

        firstShown(matcher = hasText(text, substring)).apply {
            runCatching { performScrollTo() }
            clickWhenStill()
        }
    }

    public fun rightClick(text: String) {
        step("Right-click “$text”")
        awaitText(text, false)
        firstShown(matcher = hasText(text)).rightClickWhenStill()
    }

    /** The first shown text that draws them is used: a text field can say more text than it draws. */
    public fun clickWords(words: String) {
        step("Click “$words”")

        awaitText(words, true)

        // A text's links can follow it by a frame: a click before they settle lands on plain words.
        ui.waitForIdle()

        val drawn = drawing(words, true)

        val isOutOfSight = ui.onAllNodes(drawn).fetchSemanticsNodes().isEmpty()

        if (isOutOfSight) scrollLists(drawn, true)

        val node = ui.nodes(drawn).sortedByDescending { it.isShown() }.firstOrNull {
            layoutOf(node = it.fetchSemanticsNode()) != null
        } ?: throw CaseFailure("\"$words\" is not in a text that can be clicked")

        runCatching { node.performScrollTo() }

        val layout = layoutOf(node.fetchSemanticsNode())
            ?: throw CaseFailure("\"$words\" is not in a text that can be clicked")

        // Click the first word: words wrapping onto two lines have a line's end at their middle, not the link.
        val firstWord = words.substringBefore(' ')

        val start = layout.layoutInput.text.indexOf(words)

        val box = layout.getBoundingBox(start + firstWord.length / 2)

        node.performMouseInput { click(box.center) }
    }

    private fun drawing(text: String, substring: Boolean): SemanticsMatcher = hasText(
        text = text,
        substring = substring
    ) and SemanticsMatcher("draws \"$text\"") { node ->
        layoutOf(node)
            ?.layoutInput
            ?.text
            ?.contains(other = text) ?: true
    }

    private fun layoutOf(node: SemanticsNode): TextLayoutResult? {
        val layouts = mutableListOf<TextLayoutResult>()

        node
            .config
            .getOrNull(SemanticsActions.GetTextLayoutResult)
            ?.action
            ?.invoke(layouts)

        return layouts.firstOrNull()
    }

    /** [isBackedOff] scrolls back a little, so a sticky header does not cover the row. */
    private fun scrollLists(
        target: SemanticsMatcher,
        isBackedOff: Boolean = false,
        lists: SemanticsMatcher = hasScrollToNodeAction()
    ): Boolean {
        val found = ui.onAllNodes(lists)
        val count = found.fetchSemanticsNodes().size

        return (0 until count).any { index ->
            val list = found[index]
            val isMade = runCatching { list.performScrollToNode(target) }.isSuccess
            if (isMade && isBackedOff) list.scrollBack()
            isMade
        }
    }

    private fun SemanticsNodeInteraction.scrollBack() {
        val back = -fetchSemanticsNode().size.height * SCROLL_BACK_SHARE
        performSemanticsAction(SemanticsActions.ScrollBy) { scrollBy -> scrollBy(0f, back) }
        ui.waitForIdle()
    }

    public fun clickIcon(label: String) {
        step("Click the $label button")
        val icon = hasContentDescription(label)
        expect(icon, "expected a button labeled \"$label\", it did not appear")
        firstShown(icon).clickWhenStill()
    }

    /** With a dialog open, the keyboard goes to its field even if the window's own field keeps focus. */
    public fun type(text: String) {
        step("Type “$text”")
        val field = isFocused() and hasSetTextAction()

        expect(field, "nothing was ready to type \"$text\" in: click a text field first")

        val inDialog = field and hasAnyAncestor(isDialog())
        val isInDialog = ui.onAllNodes(inDialog).fetchSemanticsNodes().isNotEmpty()
        val typed = if (isInDialog) inDialog else field
        ui.onNode(matcher = typed).performTextInput(text)
    }

    public fun clearText() {
        step("Clear the field")
        val field = isFocused() and hasSetTextAction()
        expect(field, "nothing was ready to clear: click a text field first")
        ui.onNode(field).performTextClearance()
    }

    public fun press(shortcut: Shortcut) {
        step("Press ${shortcut.describe(system)}")

        keyboardTarget().performKeyInput {
            withKeysDown(shortcut.modifierKeysOn(system)) {
                pressKey(shortcut.key)
            }
        }
    }

    public fun press(key: Key) {
        step("Press ${keyName(key)}")
        keyboardTarget().performKeyInput { pressKey(key) }
    }

    public fun scrollTo(
        text: String,
        substring: Boolean = false,
        list: SemanticsMatcher? = null
    ) {
        step("Scroll to “$text”")

        val drawn = drawing(text, substring)
        val target = if (list == null) drawn else drawn and hasAnyAncestor(list)
        val lists = list ?: hasScrollToNodeAction()

        fun isMade() = ui.onAllNodes(target).fetchSemanticsNodes().isNotEmpty()

        // The list may still be loading, so look again after scrolling: a long one can take a slow machine all the
        // time.
        waitFor("expected a list holding \"$text\", none had it") {
            val isFound =
                isMade() ||
                    scrollLists(target, lists = lists) ||
                    isMade()

            try {
                if (isFound) ui.onAllNodes(target).onFirst().performScrollTo()
                isFound
            } catch (exception: AssertionError) {
                // A list that loads again drops the row just found: it is looked for again.
                if (isMade()) throw exception
                false
            }
        }
    }

    public fun expectText(text: String, substring: Boolean = false) {
        step("Expect “$text”")
        awaitText(text, substring)
    }

    private fun awaitText(text: String, substring: Boolean) {
        expect(hasText(text, substring), "expected to see \"$text\", it did not appear")
    }

    public fun expectNoText(text: String, substring: Boolean = false) {
        step("Expect no “$text”")

        val holds = holdsInTime {
            !isTextShown(text, substring)
        }

        if (!holds) throw CaseFailure("expected \"$text\" to go away, it stayed")
    }

    /** [expectNoText] passes a text that has not appeared yet; this watches that it never does. */
    public fun expectTextStaysAway(
        text: String,
        substring: Boolean = false,
        settleMillis: Long = DEFAULT_SETTLE_MILLIS
    ) {
        step("Expect “$text” never to show")

        val appeared = holdsInTime(settleMillis) {
            isTextShown(text, substring)
        }

        if (appeared) throw CaseFailure("expected \"$text\" to stay away, it appeared")
    }

    // A node can leave between counting and looking at it: gone counts as not shown.
    private fun isTextShown(text: String, substring: Boolean): Boolean = ui.nodes(hasText(text, substring)).any {
        it.isShown()
    }

    public fun file(path: String): Path = files.resolve(path)

    public fun expectFile(path: String, content: String? = null, containing: String? = null) {
        step("Expect the file “$path”")
        files.expectFile(path, content, containing)
    }

    public fun expectFileStays(
        path: String,
        content: String,
        settleMillis: Long = DEFAULT_SETTLE_MILLIS
    ) {
        step("Expect the file “$path” to stay as it is")
        val file = files.resolve(path)

        val changed = holdsInTime(settleMillis) {
            Files.readString(file) != content
        }

        if (changed) throw CaseFailure("expected \"$path\" to stay as it was, it changed")
    }

    public fun settle(millis: Long = DEFAULT_SETTLE_MILLIS) {
        holdsInTime(millis) { false }
    }

    public fun expectNoFile(path: String) {
        step("Expect no file “$path”")
        files.expectNoFile(path)
    }

    private fun expect(matcher: SemanticsMatcher, failure: String) {
        waitFor(failure) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    public fun waitFor(
        failure: String,
        timeoutMillis: Long = waitMillis,
        condition: () -> Boolean
    ) {
        try {
            ui.waitUntil(timeoutMillis = timeoutMillis, condition = condition)
        } catch (exception: ComposeTimeoutException) {
            throw CaseFailure(message = failure).apply { initCause(exception) }
        }
    }

    // Only shown elements: a panel being hidden can still hold the same text.

    /** A panel still filling in can move an element between press and release, which leaves a press with no click. */
    public fun SemanticsNodeInteraction.clickWhenStill() {
        awaitStill()
        performClick()
    }

    public fun SemanticsNodeInteraction.rightClickWhenStill() {
        awaitStill()
        performMouseInput { rightClick() }
    }

    // An element drawn anew can be gone for a moment: it is not still until it is back.
    private fun SemanticsNodeInteraction.awaitStill() {
        ui.waitForIdle()
        var bounds: Rect? = null
        var stillSince = TimeSource.Monotonic.markNow()

        holdsInTime {
            val now = runCatching { fetchSemanticsNode().boundsInRoot }.getOrNull()

            if (now == null || now != bounds) {
                bounds = now
                stillSince = TimeSource.Monotonic.markNow()
            }

            stillSince.elapsedNow() >= STILL_TIME
        }
    }

    private fun firstShown(matcher: SemanticsMatcher): SemanticsNodeInteraction =
        ui.nodes(matcher).firstOrNull { it.isShown() } ?: ui.onAllNodes(matcher).onFirst()

    private fun holdsInTime(timeoutMillis: Long = waitMillis, condition: () -> Boolean): Boolean = try {
        ui.waitUntil(timeoutMillis = timeoutMillis, condition = condition)
        true
    } catch (_: ComposeTimeoutException) {
        false
    }

    // A click can still be moving the focus, and a key sent to the field it leaves is lost.
    private fun keyboardTarget(): SemanticsNodeInteraction {
        ui.waitForIdle()
        val focused = ui.onAllNodes(isFocused())
        val hasFocus = focused.fetchSemanticsNodes().isNotEmpty()
        // Each window and popup keeps its own focus: keys go to the topmost, the last one.
        return if (hasFocus) focused.onLast() else ui.onAllNodes(isRoot()).onFirst()
    }

    private companion object {
        const val DEFAULT_SETTLE_MILLIS = 2_000L

        const val SCROLL_BACK_SHARE = 0.3f
        val STILL_TIME = 150.milliseconds
    }
}
