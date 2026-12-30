package app.notekea.core.presentation.designsystem.components.fields

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/** The outline of a value in a form row: one control high, full width. */
@Composable
fun NotekeaFieldFrame(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = NotekeaDimensions.CompactControlSize)
            .border(
                BorderStroke(
                    NotekeaDimensions.BorderWidth,
                    MaterialTheme.colorScheme.outlineVariant
                ),
                MaterialTheme.shapes.small
            ),
        Alignment.CenterStart
    ) { content() }
}
