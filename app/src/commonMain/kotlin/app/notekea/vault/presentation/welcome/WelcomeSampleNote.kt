package app.notekea.vault.presentation.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.welcome_sample_answer
import app.notekea.resources.welcome_sample_folder
import app.notekea.resources.welcome_sample_ingredients
import app.notekea.resources.welcome_sample_ingredients_heading
import app.notekea.resources.welcome_sample_label
import app.notekea.resources.welcome_sample_question
import app.notekea.resources.welcome_sample_steps
import app.notekea.resources.welcome_sample_steps_heading
import app.notekea.resources.welcome_sample_title
import org.jetbrains.compose.resources.stringResource

private const val BULLET = "•  "
private const val PREVIEW_WIDTH_DP = 360

/**
 * A note as Notekea shows it, in the note's own type, and the chat answering from it: what the app is, at a glance,
 * while there is no recent vault. Screen readers hear only what it is, not a note that is not there.
 */
@Composable
internal fun WelcomeSampleNote(modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.welcome_sample_label)

    NotekeaCard(modifier.clearAndSetSemantics { contentDescription = label }) {
        Column(
            Modifier.padding(NotekeaDimensions.SpacingXl),
            Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            val typography = MaterialTheme.typography
            val heading = typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)

            Text(
                stringResource(Res.string.welcome_sample_folder),
                style = typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                stringResource(Res.string.welcome_sample_title),
                style = typography.displaySmall
            )

            Text(
                stringResource(Res.string.welcome_sample_ingredients_heading),
                style = heading
            )

            Text(
                stringResource(resource = Res.string.welcome_sample_ingredients)
                    .lines()
                    .joinToString("\n") { line ->
                        BULLET + line
                    },
                style = typography.bodyLarge
            )

            Text(
                stringResource(Res.string.welcome_sample_steps_heading),
                style = heading
            )

            Text(
                stringResource(Res.string.welcome_sample_steps),
                style = typography.bodyLarge
            )

            SampleAnswer()
        }
    }
}

@Composable
private fun SampleAnswer() {
    val colors = MaterialTheme.colorScheme

    Row(
        Modifier
            .padding(top = NotekeaDimensions.SpacingS)
            .fillMaxWidth()
            .background(color = colors.primaryContainer, shape = MaterialTheme.shapes.small)
            .padding(NotekeaDimensions.SpacingM),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        Icon(
            NotekeaIcons.Chat,
            null,
            Modifier.size(NotekeaDimensions.IconSize),
            colors.onPrimaryContainer
        )

        Column {
            Text(
                stringResource(Res.string.welcome_sample_question),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onPrimaryContainer
            )

            Text(
                stringResource(Res.string.welcome_sample_answer),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPrimaryContainer
            )
        }
    }
}

@Preview
@Composable
private fun WelcomeSampleNotePreview() {
    NotekeaPreviewThemes {
        WelcomeSampleNote(Modifier.width(PREVIEW_WIDTH_DP.dp))
    }
}
