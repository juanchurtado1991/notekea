package app.notekea.editor.presentation.view

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.times
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.LocalAppPreferences

/**
 * [content], the note's page, with its text at Settings → Editor's size: every style of the theme scaled by it, so
 * headings, code and the body keep their proportions. At the default size nothing changes.
 */
@Composable
internal fun NoteTextSize(content: @Composable () -> Unit) {
    val size = LocalAppPreferences.current.textSize
    val typography = MaterialTheme.typography

    if (size == AppPreferences.DEFAULT_TEXT_SIZE) return content()

    val scaled = remember(typography, size) {
        typography.scaledBy(size.toFloat() / AppPreferences.DEFAULT_TEXT_SIZE)
    }

    MaterialTheme(
        MaterialTheme.colorScheme,
        MaterialTheme.shapes,
        scaled,
        content
    )
}

private fun Typography.scaledBy(factor: Float): Typography = Typography(
    displayLarge.scaledBy(factor),
    displayMedium.scaledBy(factor),
    displaySmall.scaledBy(factor),
    headlineLarge.scaledBy(factor),
    headlineMedium.scaledBy(factor),
    headlineSmall.scaledBy(factor),
    titleLarge.scaledBy(factor),
    titleMedium.scaledBy(factor),
    titleSmall.scaledBy(factor),
    bodyLarge.scaledBy(factor),
    bodyMedium.scaledBy(factor),
    bodySmall.scaledBy(factor),
    labelLarge.scaledBy(factor),
    labelMedium.scaledBy(factor),
    labelSmall.scaledBy(factor)
)

private fun TextStyle.scaledBy(factor: Float): TextStyle = copy(
    fontSize = fontSize.scaledBy(factor),
    lineHeight = lineHeight.scaledBy(factor)
)

private fun TextUnit.scaledBy(factor: Float): TextUnit = if (isSpecified) factor * this else this

@Preview
@Composable
private fun NoteTextSizePreview() {
    NotekeaPreviewThemes {
        NoteTextSize { Text(PREVIEW_TEXT, style = MaterialTheme.typography.bodyLarge) }
    }
}

private const val PREVIEW_TEXT = "Mix the water and salt, then add the flour slowly."
