package app.notekea.autotest

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.isShown

private const val OUTLINE_BUTTON = "Outline"
private const val OUTLINE_LABEL = "Headings of this note"
private const val WAIT_MILLIS = 10_000L

/** A heading's row in the outline: the note itself shows the same words. */
fun inOutline(heading: String): SemanticsMatcher = hasText(text = heading) and
    hasAnyAncestor(hasContentDescription(OUTLINE_LABEL))

/** Shows the note's outline: a click on its dashes at the page's right edge opens the headings' card. */
fun CaseScope.showOutline() {
    awaitOutline("expected the outline's dashes at the page's edge") {
        hasLabel(OUTLINE_LABEL) || hasLabel(OUTLINE_BUTTON)
    }

    if (!hasLabel(OUTLINE_LABEL)) clickIcon(OUTLINE_BUTTON)

    awaitOutline("expected the outline's card to open from its dashes") {
        hasLabel(OUTLINE_LABEL)
    }
}

/** Waits until a note without headings shows no outline: no dashes and no card. */
fun CaseScope.expectNoOutline() {
    step("Expect no outline")

    awaitOutline("expected no outline for a note without headings") {
        !hasLabel(OUTLINE_LABEL) && !hasLabel(OUTLINE_BUTTON)
    }
}

/** Shows the outline, then waits until it lists [heading]. */
fun CaseScope.expectInOutline(heading: String) {
    showOutline()
    step("Expect “$heading” in the outline")

    awaitOutline(
        "expected \"$heading\" in the outline, it did not appear"
    ) { shown(heading) }
}

/** Shows the outline, then clicks [heading] in it. */
fun CaseScope.clickInOutline(heading: String) {
    showOutline()
    step("Click “$heading” in the outline")

    awaitOutline("expected \"$heading\" in the outline, it did not appear") {
        shown(heading)
    }

    ui.onAllNodes(inOutline(heading)).onFirst().clickWhenStill()
}

private fun CaseScope.hasLabel(label: String): Boolean =
    ui.onAllNodes(hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty()

private fun CaseScope.shown(heading: String): Boolean {
    val nodes = ui.onAllNodes(inOutline(heading))
    return (0 until nodes.fetchSemanticsNodes().size).any { nodes[it].isShown() }
}

private fun CaseScope.awaitOutline(failure: String, condition: () -> Boolean) {
    try {
        ui.waitUntil(timeoutMillis = WAIT_MILLIS, condition = condition)
    } catch (exception: ComposeTimeoutException) {
        throw CaseFailure(message = failure).apply { initCause(exception) }
    }
}
