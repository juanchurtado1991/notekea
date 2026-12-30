package app.notekea.feature.editor.presentation.toolbar

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class ToolbarFitTest {
    @Test
    fun `a wide toolbar shows every group, a narrower one moves the lists, then the links, into More`() {
        assertEquals(
            listOf(
                ToolbarFit.ALL,
                ToolbarFit.ALL,
                ToolbarFit.WITHOUT_LISTS,
                ToolbarFit.TEXT_ONLY
            ),
            listOf(800.dp, 446.dp, 445.dp, 345.dp).map { ToolbarFit.of(it) }
        )
    }
}
