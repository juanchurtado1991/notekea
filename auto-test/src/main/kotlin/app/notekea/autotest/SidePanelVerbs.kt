package app.notekea.autotest

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.hasContentDescription
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope

private const val MINIMIZE = "Minimize side panel"
private const val WAIT_MILLIS = 10_000L

/** Waits until the chat's side panel shows: its Minimize button is on screen. */
fun CaseScope.expectSidePanel() {
    step(description = "Expect the side panel")
    awaitPanel(failure = "expected the side panel to show") { isPanelShown() }
}

/** Waits until the side panel is gone. */
fun CaseScope.expectNoSidePanel() {
    step(description = "Expect no side panel")

    awaitPanel(failure = "expected the side panel to be hidden") {
        !isPanelShown()
    }
}

// A hidden panel keeps its content, squeezed to no width: what counts is whether its button has any room on screen.
private fun CaseScope.isPanelShown(): Boolean = ui
    .onAllNodes(matcher = hasContentDescription(value = MINIMIZE))
    .fetchSemanticsNodes()
    .any { !it.boundsInRoot.isEmpty }

private fun CaseScope.awaitPanel(failure: String, condition: () -> Boolean) {
    try {
        ui.waitUntil(timeoutMillis = WAIT_MILLIS, condition = condition)
    } catch (exception: ComposeTimeoutException) {
        throw CaseFailure(message = failure).apply { initCause(exception) }
    }
}
