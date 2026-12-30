package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.isShown
import com.testbuddy.nodes
import com.testbuddy.shownNodes
import kotlin.math.abs

private const val REMOVE_PROPERTY_LABEL = "Remove property"

internal fun CaseScope.openProperty(name: String) {
    click(name)
    ui.waitUntil(timeoutMillis = waitMillis) { isPropertyOpen() }
}

/** A field still being typed in takes the first Esc to restore its text, so a second closes the row. */
internal fun CaseScope.closeProperty() {
    repeat(2) {
        if (isPropertyOpen()) press(Key.Escape)
    }

    ui.waitUntil(timeoutMillis = waitMillis) {
        !isPropertyOpen()
    }
}

private fun CaseScope.isPropertyOpen(): Boolean = ui
    .onAllNodes(hasContentDescription(REMOVE_PROPERTY_LABEL))
    .fetchSemanticsNodes()
    .isNotEmpty()

internal fun CaseScope.field(text: String): SemanticsNodeInteraction = firstShownOf(
    hasSetTextAction() and hasText(text),
    "a field showing \"$text\""
)

internal fun CaseScope.editField(current: String, text: String) {
    field(current).clickWhenStill()
    // A field can show its value differently while edited (a date as 2026-11-02), so use the focused one.
    val focused = ui.onNode(isFocused() and hasSetTextAction())
    focused.performTextReplacement(text)
    focused.performKeyInput { pressKey(Key.Enter) }
}

internal fun CaseScope.onRowOf(
    rowText: String,
    matcher: SemanticsMatcher,
    anchor: SemanticsMatcher = hasText(rowText)
): SemanticsNodeInteraction {
    val row = firstShownOf(anchor, "\"$rowText\"").fetchSemanticsNode().boundsInRoot

    return ui
        .shownNodes(matcher)
        .minByOrNull { node ->
            val bounds = node.fetchSemanticsNode().boundsInRoot
            val rowDistance = abs(bounds.center.y - row.center.y) * ROW_WEIGHT
            rowDistance + if (bounds.left >= row.left) bounds.left - row.right else LEFT_PENALTY
        }
        ?: throw CaseFailure("expected something next to \"$rowText\", there is nothing")
}

internal fun CaseScope.clickOnRowOf(rowText: String, label: String) {
    onRowOf(rowText, hasContentDescription(label)).clickWhenStill()
}

private fun CaseScope.firstShownOf(matcher: SemanticsMatcher, what: String): SemanticsNodeInteraction {
    var found: SemanticsNodeInteraction? = null

    runCatching {
        ui.waitUntil(timeoutMillis = waitMillis) {
            found = ui.nodes(matcher).firstOrNull { it.isShown() }
            found != null
        }
    }

    return found ?: throw CaseFailure("expected $what, it did not appear")
}

// A row counts far more than distance along it, and what is left of the anchor is never on its row.
private const val ROW_WEIGHT = 10f
private const val LEFT_PENALTY = 100_000f
