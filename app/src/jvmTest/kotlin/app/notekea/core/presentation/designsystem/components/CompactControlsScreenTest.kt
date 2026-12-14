package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.nodes
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Buttons are macOS push buttons (24 dp, redesign 5A) and one-line text fields a control tall, not Material's 40 and
 * 56 dp, however long their placeholder.
 */
class CompactControlsScreenTest {
    @Test
    fun `every button style is a push button tall and a one line text field a control`() {
        var heights = emptyMap<String, Float>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(density = 1f)) {
                NotekeaTheme(darkTheme = false) {
                    Column {
                        NotekeaButtonStyle.entries.forEach {
                            NotekeaButton(
                                text = it.name,
                                onClick = {
                                },
                                modifier = Modifier.testTag(tag = it.name),
                                style = it
                            )
                        }

                        NotekeaTextField(
                            value = "",
                            onValueChange = {},
                            modifier = Modifier.fillMaxWidth().testTag(tag = FIELD),
                            placeholder = FIELD
                        )

                        // The developer's smoke of 2026-12-14: a long placeholder in a narrow field wrapped to two lines.
                        NotekeaTextField(
                            value = "",
                            onValueChange = {},
                            modifier = Modifier.width(width = NARROW_DP.dp).testTag(tag = NARROW),
                            placeholder = LONG_PLACEHOLDER
                        )
                    }
                }
            }.use { scene ->
                repeat(times = SETTLE_FRAMES) { scene.render(nanoTime = it * FRAME_NANOS) }

                heights = scene
                    .nodes()
                    .mapNotNull { node ->
                        node
                            .config
                            .getOrNull(SemanticsProperties.TestTag)
                            ?.let {
                                it to node.boundsInRoot.height
                            }
                    }
                    .toMap()
            }
        }

        val button = NotekeaDimensions.PushButtonHeight.value

        assertEquals(
            expected = NotekeaButtonStyle
                .entries
                .associate { style ->
                    style.name to button
                }
                .plus(FIELD to NotekeaDimensions.ControlHeight.value)
                .plus(NARROW to NotekeaDimensions.ControlHeight.value),
            actual = heights
        )
    }

    companion object {
        private const val FIELD = "field"
        private const val FRAME_NANOS = 16_000_000L
        private const val HEIGHT = 400
        private const val LONG_PLACEHOLDER = "Nombre de la carpeta"
        private const val NARROW = "narrow"
        private const val NARROW_DP = 100
        private const val SETTLE_FRAMES = 3
        private const val WIDTH = 400
    }
}
