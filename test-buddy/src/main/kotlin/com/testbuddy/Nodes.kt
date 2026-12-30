package com.testbuddy

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction

public fun ComposeUiTest.nodes(matcher: SemanticsMatcher): List<SemanticsNodeInteraction> {
    val nodes = onAllNodes(matcher)
    return List(nodes.fetchSemanticsNodes().size) { nodes[it] }
}

public fun ComposeUiTest.shownNodes(matcher: SemanticsMatcher): List<SemanticsNodeInteraction> =
    nodes(matcher).filter { it.isShown() }
