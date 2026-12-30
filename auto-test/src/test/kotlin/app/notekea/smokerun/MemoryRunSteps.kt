@file:OptIn(ExperimentalTestApi::class)

package app.notekea.smokerun

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.waitUntilAtLeastOneExists

private const val CLOSE_TAB = "Close tab"
private const val END_MILLIS = 10_000L
private const val MAX_TABS = 100
private const val MILLIS = 1_000L
private const val MINUTE = 60L
private const val RECENT = "Recent"

// A wheel turn scrolls far less on macOS than on Linux; scrolling stops once the end is drawn.
private const val SCROLL_STEPS = 2_000
private const val SOURCE_SCROLL_STEPS = 240
private const val SEARCH_MILLIS = 60_000L
private const val SEARCH_PLACEHOLDER = "Search the text of your notes"
private const val SCROLL_TICKS = 25f
private const val SWITCH_VAULT = "Open another vault"

internal fun ComposeUiTest.measureVault(
    app: SmokeRunApp,
    run: String,
    vault: String,
    notes: List<Pair<String, String>>,
    search: Pair<String, String>,
    openMillis: Long,
    longNote: Pair<String, String>?
) {
    SmokeRunReport.sample(run, "opened")

    notes.forEach { (name, text) ->
        openNote(name, text, openMillis)
    }

    SmokeRunReport.sample(run, "${notes.size}-notes-open")

    closeAllTabs()

    SmokeRunReport.sample(run, "notes-closed")

    searchText(search.first, search.second)

    SmokeRunReport.sample(run, "text-searched")

    longNote?.let { (name, text) ->
        scrollLongNote(run, name, text)
        closeAllTabs()
    }

    idle(run)
    leaveVault()
    waitForText(RECENT)

    SmokeRunReport.sample(run, "vault-closed")

    onNode(hasText(vault)).performClick()
    waitForIdle()

    waitUntil(timeoutMillis = openMillis) {
        onAllNodes(hasContentDescription(SWITCH_VAULT)).fetchSemanticsNodes().isNotEmpty()
    }

    SmokeRunReport.sample(run, "reopened")
}

internal fun ComposeUiTest.searchText(word: String, result: String) {
    pressShortcut(Key.F, true)

    waitForText(SEARCH_PLACEHOLDER)
    val field = onNode(hasSetTextAction() and hasText(SEARCH_PLACEHOLDER))
    field.performTextInput(word)

    waitForText(result, true, SEARCH_MILLIS)

    onNode(matcher = hasSetTextAction() and hasText(word)).performKeyInput {
        pressKey(Key.Escape)
    }

    waitForIdle()
}

private fun ComposeUiTest.scrollLongNote(run: String, name: String, end: String) {
    openNote(name, name)
    scrollDownTo(end)
    SmokeRunReport.sample(run, "long-note")
    pressShortcut(Key.E)
    waitForIdle()
    // Source draws no block to mark its end, so the one text field is scrolled a fixed way down.
    repeat(SOURCE_SCROLL_STEPS) { scrollDown() }
    SmokeRunReport.sample(run, "long-note-source")
}

/** The text field always holds the whole note, so only drawn text says the end is on screen. */
private fun ComposeUiTest.scrollDownTo(end: String) {
    val drawn = SemanticsMatcher("draws \"$end\"") { node ->
        node
            .config
            .getOrNull(key = SemanticsProperties.Text)
            ?.any { it.text.contains(end) } == true
    }

    repeat(SCROLL_STEPS) {
        if (onAllNodes(drawn).fetchSemanticsNodes().isNotEmpty()) return
        scrollDown()
    }

    waitUntilAtLeastOneExists(drawn, END_MILLIS)
}

private fun ComposeUiTest.scrollDown() {
    window().performMouseInput {
        moveTo(Offset(width * 0.6f, height * 0.5f))

        scroll(SCROLL_TICKS)
    }

    waitForIdle()
}

internal fun ComposeUiTest.closeAllTabs() {
    val closeButtons = { onAllNodes(hasContentDescription(CLOSE_TAB)) }

    repeat(MAX_TABS) {
        if (closeButtons().fetchSemanticsNodes().isEmpty()) {
            return
        }

        closeButtons().onFirst().performClick()
        waitForIdle()
    }

    error("Tabs still open after closing $MAX_TABS")
}

internal fun idle(run: String) {
    val idle = SmokeRunReport.idleSeconds
    if (idle <= 0) return
    Thread.sleep(minOf(idle, MINUTE) * MILLIS)

    SmokeRunReport.sample(run, "idle-1min")

    if (idle > MINUTE) {
        Thread.sleep((idle - MINUTE) * MILLIS)
        SmokeRunReport.sample(run, "idle-${idle}s")
    }
}
