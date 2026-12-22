package app.notekea.tree.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.outline.OutlineContent
import app.notekea.editor.presentation.outline.OutlineRail
import app.notekea.tree.presentation.model.TreePreviewData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What a change recomposes, counted with Compose's tracer: moving the tree's selection touches the two rows concerned,
 * not all of them, and the editor's scrolling moves the outline's highlight without recomposing the side panel.
 */
@OptIn(InternalComposeTracingApi::class)
class TreeRecompositionTest {
    private val clock = SceneClock()

    @Test
    fun `moving the selection recomposes only the two rows it leaves and reaches`() {
        val rows = TreePreviewData.state().rows

        var state by mutableStateOf(
            TreePreviewData.state().copy(selectedPath = rows.first().path)
        )

        val traced = mutableListOf<String>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) { TreeList(state, {}) }
            }.use { scene ->
                clock.settle(scene)

                tracing(traced) {
                    state = state.copy(selectedPath = rows.last().path)
                    clock.settle(scene)
                }
            }
        }

        assertTrue(
            rows.size > 2,
            "the preview tree has ${rows.size} rows"
        )

        assertEquals(
            2,
            traced.count { it.contains(".TreeEntryRow (") }
        )
    }

    @Test
    fun `the view scrolling to another heading never recomposes the outline`() {
        var current by mutableIntStateOf(0)
        val traced = mutableListOf<String>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    Box(Modifier.fillMaxSize()) {
                        OutlineRail(
                            OutlineContent(
                                OutlineFinder().headings(BODY),
                                { current },
                                {},
                                {}
                            ),
                            null
                        )
                    }
                }
            }.use { scene ->
                clock.settle(scene)

                tracing(traced) {
                    current = 1
                    clock.settle(scene)
                }
            }
        }

        assertEquals(
            emptyList(),
            traced.filter {
                it.contains(".OutlineRail (") || it.contains(".OutlineTicks (")
            }
        )
    }

    private fun tracing(into: MutableList<String>, block: () -> Unit) {
        Composer.setTracer(
            object : CompositionTracer {
                override fun isTraceInProgress(): Boolean = true

                override fun traceEventEnd() = Unit

                override fun traceEventStart(key: Int, dirty1: Int, dirty2: Int, info: String) {
                    into += info
                }
            }
        )

        try {
            block()
        } finally {
            Composer.setTracer(
                object : CompositionTracer {
                    override fun isTraceInProgress(): Boolean = false

                    override fun traceEventEnd() = Unit

                    override fun traceEventStart(
                        key: Int,
                        dirty1: Int,
                        dirty2: Int,
                        info: String
                    ) = Unit
                }
            )
        }
    }

    companion object {
        private const val BODY = "# One\n\n## Two\n\n## Three\n"
        private const val HEIGHT = 480
        private const val WIDTH = 340
    }
}
