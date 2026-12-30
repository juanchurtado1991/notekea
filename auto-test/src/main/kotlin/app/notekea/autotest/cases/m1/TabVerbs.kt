package app.notekea.autotest.cases.m1

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import app.notekea.autotest.clickInTree
import app.notekea.autotest.left
import app.notekea.core.designsystem.TestTags
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.HostSystem
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.nodes
import com.testbuddy.shownNodes

private const val DRAG_STEPS = 12

internal fun CaseScope.tab(name: String): SemanticsNodeInteraction {
    var found: SemanticsNodeInteraction? = null

    ui.waitUntil(timeoutMillis = waitMillis) {
        found = tabsShowing(name).firstOrNull()
        found != null
    }

    return found ?: throw CaseFailure("expected a tab \"$name\", there is none")
}

internal fun CaseScope.tabsShowing(name: String): List<SemanticsNodeInteraction> {
    return ui
        .shownNodes(hasText(name) and hasAnyAncestor(hasTestTag(TestTags.TABS)))
        .sortedBy { it.left() }
}

internal fun CaseScope.expectTabOrder(names: List<String>) {
    val lefts = names.map { tab(it).left() }

    if (lefts != lefts.sorted()) {
        throw CaseFailure("expected the tabs ${names.joinToString()} in that order")
    }
}

internal fun CaseScope.expectNoTab(name: String) {
    ui.waitUntil(timeoutMillis = waitMillis) { tabsShowing(name).isEmpty() }
}

internal fun CaseScope.middleClick(node: SemanticsNodeInteraction) {
    node.performMouseInput {
        moveTo(center)
        press(MouseButton.Tertiary)
        release(MouseButton.Tertiary)
    }
}

internal fun CaseScope.rightClickTab(name: String) {
    tab(name = name).performMouseInput { this.rightClick() }
}

internal fun CaseScope.modClick(node: SemanticsNodeInteraction) {
    val mod = if (system == HostSystem.MACOS) Key.MetaLeft else Key.CtrlLeft
    node.performKeyInput { keyDown(mod) }
    node.performMouseInput { this.click() }
    node.performKeyInput { keyUp(mod) }
}

internal fun CaseScope.closeTabWithX(name: String) {
    tab(name = name).performMouseInput { moveTo(center) }

    val closes = ui.onAllNodes(hasContentDescription("Close tab"))
    ui.waitUntil(timeoutMillis = waitMillis) { closes.fetchSemanticsNodes().isNotEmpty() }
    val tabBounds = tab(name).fetchSemanticsNode().boundsInRoot
    val close = ui.nodes(hasContentDescription("Close tab")).minBy {
        val bounds = it.fetchSemanticsNode().boundsInRoot
        kotlin.math.abs(bounds.left - tabBounds.right)
    }

    close.performMouseInput { this.click() }
}

internal fun CaseScope.dragTab(name: String, by: Offset) {
    tab(name = name).performMouseInput {
        moveTo(center)
        press()
        repeat(DRAG_STEPS) { moveBy(by / DRAG_STEPS.toFloat()) }
        release()
    }
}

internal fun CaseScope.tabLeft(name: String): Float = tab(name)
    .fetchSemanticsNode()
    .boundsInRoot
    .left

internal fun CaseScope.tabCenterX(name: String): Float = tab(name)
    .fetchSemanticsNode()
    .boundsInRoot
    .center
    .x

internal fun CaseScope.expandInTree(name: String) {
    clickInTree(name)
    tab(name)
    press(Mod + Key.W)
    expectNoTab(name)
}
