package com.testbuddy

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction

/** Every node [matcher] finds now, each to look at or act on. */
public fun ComposeUiTest.nodes(matcher: SemanticsMatcher): List<SemanticsNodeInteraction> {
    val nodes = onAllNodes(matcher)
    return List(nodes.fetchSemanticsNodes().size) { nodes[it] }
}

/** The nodes [matcher] finds that are on screen now. */
public fun ComposeUiTest.shownNodes(matcher: SemanticsMatcher): List<SemanticsNodeInteraction> =
    nodes(matcher).filter { it.isShown() }
