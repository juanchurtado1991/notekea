package app.notekea.core.presentation.designsystem.components

import app.notekea.core.presentation.designsystem.components.feedback.StatusIndicator
import app.notekea.core.presentation.designsystem.theme.HarborSchemes
import kotlin.test.Test
import kotlin.test.assertEquals

class StatusIndicatorTest {
    @Test
    fun `each state maps to its semantic role in both themes`() {
        listOf(HarborSchemes.light, HarborSchemes.dark).forEach { scheme ->
            assertEquals(
                expected = listOf(scheme.primary, scheme.error, scheme.onSurfaceVariant),
                actual = StatusIndicator.entries.map { it.color(colorScheme = scheme) }
            )
        }
    }
}
