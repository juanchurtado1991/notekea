package app.notekea.autotest

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import com.testbuddy.CaseScope
import com.testbuddy.shownNodes

private const val OUTLINE_BUTTON = "Outline"
private const val OUTLINE_LABEL = "Headings of this note"

fun inOutline(heading: String): SemanticsMatcher = hasText(text = heading) and
    hasAnyAncestor(hasContentDescription(OUTLINE_LABEL))

fun CaseScope.showOutline() {
    waitFor("expected the outline's dashes at the page's edge") {
        hasLabel(OUTLINE_LABEL) || hasLabel(OUTLINE_BUTTON)
    }

    if (!hasLabel(OUTLINE_LABEL)) clickIcon(OUTLINE_BUTTON)

    waitFor("expected the outline's card to open from its dashes") {
        hasLabel(OUTLINE_LABEL)
    }
}

fun CaseScope.expectNoOutline() {
    step("Expect no outline")

    waitFor("expected no outline for a note without headings") {
        !hasLabel(OUTLINE_LABEL) && !hasLabel(OUTLINE_BUTTON)
    }
}

fun CaseScope.expectInOutline(heading: String) {
    showOutline()
    step("Expect “$heading” in the outline")

    waitFor("expected \"$heading\" in the outline, it did not appear") { shown(heading) }
}

fun CaseScope.clickInOutline(heading: String) {
    showOutline()
    step("Click “$heading” in the outline")

    waitFor("expected \"$heading\" in the outline, it did not appear") {
        shown(heading)
    }

    ui.onAllNodes(inOutline(heading)).onFirst().clickWhenStill()
}

fun CaseScope.hasLabel(label: String): Boolean =
    ui.onAllNodes(hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty()

private fun CaseScope.shown(heading: String): Boolean = ui.shownNodes(inOutline(heading)).isNotEmpty()
