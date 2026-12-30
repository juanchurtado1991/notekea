package app.notekea.autotest

import androidx.compose.ui.test.hasContentDescription
import com.testbuddy.CaseScope

private const val MINIMIZE = "Minimize side panel"

fun CaseScope.expectSidePanel() {
    step("Expect the side panel")
    waitFor("expected the side panel to show") { isPanelShown() }
}

fun CaseScope.expectNoSidePanel() {
    step("Expect no side panel")

    waitFor("expected the side panel to be hidden") {
        !isPanelShown()
    }
}

// A hidden panel keeps its content, squeezed to no width, so check whether its button has any room.
private fun CaseScope.isPanelShown(): Boolean = ui
    .onAllNodes(matcher = hasContentDescription(MINIMIZE))
    .fetchSemanticsNodes()
    .any { !it.boundsInRoot.isEmpty }
