package app.notekea.feature.editor.presentation.view

import kotlin.test.Test
import kotlin.test.assertEquals

class EditorBringIntoViewSpecTest {
    @Test
    fun `it scrolls only as needed and ignores a request as tall as the editor`() {
        assertEquals(
            listOf(0f, 0f, -30f, 50f, 0f),
            listOf(
                EditorBringIntoViewSpec.calculateScrollDistance(
                    200f,
                    20f,
                    500f
                ),
                EditorBringIntoViewSpec.calculateScrollDistance(
                    0f,
                    20f,
                    500f
                ),
                EditorBringIntoViewSpec.calculateScrollDistance(
                    -30f,
                    20f,
                    500f
                ),
                EditorBringIntoViewSpec.calculateScrollDistance(
                    530f,
                    20f,
                    500f
                ),
                EditorBringIntoViewSpec.calculateScrollDistance(
                    -300f,
                    1_200f,
                    500f
                )
            )
        )
    }
}
