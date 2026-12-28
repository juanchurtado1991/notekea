package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.chat_day_new

/** Which note is today's, for a change that writes in it: one of [notes], or a new one (null). */
@Composable
internal fun ChatDayChoice(notes: List<RelativePath>, onChoose: (RelativePath?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        notes.forEach { note ->
            NotekeaButton(
                note.bare(),
                { onChoose(note) },
                style = NotekeaButtonStyle.SECONDARY
            )
        }

        NotekeaButton(
            replyString(Res.string.chat_day_new),
            { onChoose(null) },
            style = NotekeaButtonStyle.SECONDARY
        )
    }
}

@Preview
@Composable
private fun ChatDayChoicePreview() {
    NotekeaPreviewThemes {
        ChatDayChoice(
            listOf(RelativePath("Diary/28 كانون الأول 2026.md")),
            {}
        )
    }
}
