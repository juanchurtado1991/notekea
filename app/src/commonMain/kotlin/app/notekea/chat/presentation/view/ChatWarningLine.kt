package app.notekea.chat.presentation.view

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes

/** What the person is to look at before trusting an answer or a card: what was left out of it, or made up. */
@Composable
internal fun ChatWarningLine(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error
    )
}

@Preview
@Composable
private fun ChatWarningLinePreview() {
    NotekeaPreviewThemes { ChatWarningLine("No longer in the note: Rope, Call Ana") }
}
