package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.finish.Remembering
import app.notekea.chat.domain.turn.Chosen
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.fields.NotekeaLabeledCheckbox
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.chat_remember_choice
import app.notekea.resources.chat_remember_where

/**
 * The answers to a question back (`ask_user`), a button each sent as the next message ([onChoose]); when it asked which
 * note a name means ([remembering]), a checkbox keeps the one it stands for ([choices]) in memory ([onRemember]).
 */
@Composable
internal fun ChatAskedOptions(
    options: List<String>,
    onChoose: (String) -> Unit,
    onRemember: (String) -> Unit,
    choices: Map<String, Chosen>,
    remembering: Remembering?,
    modifier: Modifier = Modifier
) {
    // Ticked only until an answer is chosen: a view's own state, never the chat's, kept while the list scrolls.
    var isRemembered by rememberSaveable(remembering) { mutableStateOf(false) }

    Column(
        modifier,
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
            verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            options.forEach { option ->
                // A remembered answer is kept before it is asked, so the next turn already reads it.
                fun choose() {
                    val line = choices[option]?.let { remembering?.lineFor(it.note) }
                    if (isRemembered && line != null) onRemember(line)
                    isRemembered = false
                    onChoose(option)
                }

                NotekeaButton(
                    option,
                    { choose() },
                    style = NotekeaButtonStyle.SECONDARY
                )
            }
        }

        if (remembering != null) {
            NotekeaLabeledCheckbox(
                isRemembered,
                { isRemembered = !isRemembered },
                replyString(Res.string.chat_remember_choice)
            )

            NotekeaMutedText(replyString(Res.string.chat_remember_where, remembering.said))
        }
    }
}

@Preview
@Composable
private fun ChatAskedOptionsPreview() {
    NotekeaPreviewThemes {
        ChatAskedOptions(
            listOf("Laura Castro", "Laura Méndez"),
            remembering = Remembering(
                "Laura",
                listOf(RelativePath("People/Laura Castro.md"))
            ),
            choices = emptyMap(),
            onChoose = {},
            onRemember = {}
        )
    }
}
