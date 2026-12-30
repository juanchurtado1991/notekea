@file:OptIn(ExperimentalTestApi::class)

package app.notekea.smokerun

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.compose.ui.test.withKeysDown
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.PlatformConventions
import org.koin.mp.KoinPlatform
import java.io.File
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val WAIT_MILLIS = 10_000L
private val RUN_TIMEOUT = 5.minutes
private const val OPEN_FOLDER = "Open folder…"
private const val SWITCH_VAULT = "Open another vault"

internal fun ComposeUiTest.waitForText(
    text: String,
    substring: Boolean = false,
    timeoutMillis: Long = WAIT_MILLIS
) = waitUntilAtLeastOneExists(hasText(text, substring), timeoutMillis)

internal fun ComposeUiTest.leaveVault() {
    onNode(hasContentDescription(SWITCH_VAULT)).performClick()
    waitForText("Open another vault?")
    onNode(hasText(SWITCH_VAULT)).performClick()
}

internal fun ComposeUiTest.scrollToText(text: String) {
    val lists = onAllNodes(hasScrollToNodeAction())

    waitUntil("a list holds \"$text\"", WAIT_MILLIS) {
        (0 until lists.fetchSemanticsNodes().size).any { index ->
            runCatching {
                lists[index].performScrollToNode(hasText(text))
            }.isSuccess
        }
    }
}

internal fun ComposeUiTest.openVault(
    app: SmokeRunApp,
    name: String,
    shownNote: String,
    timeoutMillis: Long = WAIT_MILLIS
) {
    app.folderPicker.nextPick = app.vaultPath(name)
    // The welcome screen shows its actions only after reading the recent vaults, later on slow machines.
    waitForText(OPEN_FOLDER)
    onNodeWithText(OPEN_FOLDER).performClick()
    waitForText(shownNote, timeoutMillis = timeoutMillis)
}

/** A tooltip or menu open over the window is a root of its own. */
internal fun ComposeUiTest.window() = onAllNodes(isRoot()).onFirst()

internal fun ComposeUiTest.pressShortcut(key: Key, withShift: Boolean = false) {
    val isMac = KoinPlatform
        .getKoin()
        .get<PlatformConventions>()
        .operatingSystem == OperatingSystem.MACOS

    val modifiers = listOfNotNull(if (isMac) Key.MetaLeft else Key.CtrlLeft, Key.ShiftLeft.takeIf { withShift })

    window().performKeyInput {
        withKeysDown(modifiers) { pressKey(key) }
    }
}

internal const val SAMPLE_VAULT = "Sample Vault"
private const val FIND_NOTE = "Find a note by name or alias"
private const val START = "start"
private const val END = "end"

internal fun smokeRun(
    name: String,
    vaults: List<String> = listOf(SAMPLE_VAULT),
    prepare: (vaults: java.io.File) -> Unit = {},
    block: suspend ComposeUiTest.(SmokeRunApp) -> Unit
) = SmokeRunApp(vaults = vaults, prepare = prepare).use { app ->
    runComposeUiTest(testTimeout = RUN_TIMEOUT + SmokeRunReport.idleSeconds.seconds * 2) {
        setContent { app.Content() }
        SmokeRunReport.sample(name, START)
        block(app)
        waitForIdle()
        SmokeRunReport.sample(name, END)
    }
}

internal fun ComposeUiTest.openNote(
    name: String,
    shownText: String,
    timeoutMillis: Long = WAIT_MILLIS
) {
    pressShortcut(Key.P)
    waitForText(FIND_NOTE)
    onNode(matcher = hasSetTextAction() and hasText(FIND_NOTE)).performTextInput(name)

    // The typed name is at once in the search field, so wait for it outside the field before Enter.
    waitUntilAtLeastOneExists(hasText(text = name) and !hasSetTextAction(), timeoutMillis)

    onNode(matcher = hasSetTextAction() and hasText(name)).performKeyInput {
        pressKey(Key.Enter)
    }

    waitForText(shownText, true, timeoutMillis)
}

internal fun ComposeUiTest.editor(textPart: String) = onNode(hasSetTextAction() and hasText(textPart, true))

internal fun ComposeUiTest.waitForFile(
    app: SmokeRunApp,
    path: String,
    part: String
) = waitUntil(timeoutMillis = WAIT_MILLIS) {
    // Windows refuses a read while the app replaces the file, so the wait goes on.
    File(app.vaultPath(SAMPLE_VAULT), path).let {
        it.exists() &&
            runCatching { it.readText() }.getOrDefault(defaultValue = "").contains(part)
    }
}
