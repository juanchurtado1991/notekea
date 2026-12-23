package app.notekea.charts.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.ChartEdit
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalWindowCloseGuard
import app.notekea.core.presentation.platform.WindowCloseGuard
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** Words typed in a box and not entered are its words, however its chart is left. */
@OptIn(ExperimentalTestApi::class)
class ChartWordsTest {
    private val chart = ChartSamples.ORDERS
    private val id = chart.nodes.first().id
    private val guard = WindowCloseGuard()
    private val edits = mutableListOf<ChartEdit>()
    private var isShown by mutableStateOf(true)

    private val editing = ChartEditing { chart }.apply {
        fit(Size(WIDTH.toFloat(), HEIGHT.toFloat()), 1f)
        writing = id
    }

    @Test
    fun `the window closing says them before the chart is saved`() = runComposeUiTest {
        val saved = mutableListOf<ChartEdit>()

        // Registered before the field's, as the charts' own save is.
        setWords { guard.register(false) { saved.addAll(edits) } }
        type()
        runOnIdle { runBlocking { guard.beforeClose() } }

        assertEquals(listOf<ChartEdit>(WRITTEN), saved)
    }

    @Test
    fun `another tab taking the chart's place says them, once`() = runComposeUiTest {
        setWords()
        type()
        isShown = false
        waitForIdle()

        assertEquals(listOf<ChartEdit>(WRITTEN), edits)
    }

    @Test
    fun `Escape drops them, and leaving the chart then says nothing`() = runComposeUiTest {
        setWords()
        type()
        onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Escape) }
        isShown = false
        waitForIdle()

        assertEquals(emptyList(), edits)
    }

    private fun ComposeUiTest.setWords(beforeField: () -> Unit = {}) {
        beforeField()

        setContent {
            NotekeaTheme(false) {
                CompositionLocalProvider(LocalWindowCloseGuard provides guard) {
                    Box(Modifier.size(WIDTH.dp, HEIGHT.dp)) {
                        if (isShown) ChartWords(chart, editing) { edits += it }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.type() {
        onNode(hasSetTextAction()).performTextReplacement(WORDS)
        waitForIdle()
    }

    private companion object {
        const val WIDTH = 600
        const val HEIGHT = 400
        const val WORDS = "Shipped"
        val WRITTEN = ChartEdit.Write(
            ChartSamples.ORDERS.nodes
                .first()
                .id,
            WORDS
        )
    }
}
