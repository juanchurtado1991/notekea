package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.chat_day_new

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
