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
    val label = stringResource(resource = Res.string.welcome_sample_label)

    NotekeaCard(modifier = modifier.clearAndSetSemantics { contentDescription = label }) {
        Column(
            modifier = Modifier.padding(all = NotekeaDimensions.SpacingXl),
            verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
        ) {
            val typography = MaterialTheme.typography
            val heading = typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)

            Text(
                text = stringResource(resource = Res.string.welcome_sample_folder),
                style = typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = stringResource(resource = Res.string.welcome_sample_title),
                style = typography.displaySmall
            )

            Text(
                text = stringResource(resource = Res.string.welcome_sample_ingredients_heading),
                style = heading
            )

            Text(
                text = stringResource(resource = Res.string.welcome_sample_ingredients)
                    .lines()
                    .joinToString(separator = "\n") { line ->
                        BULLET + line
                    },
                style = typography.bodyLarge
            )

            Text(
                text = stringResource(resource = Res.string.welcome_sample_steps_heading),
                style = heading
            )

            Text(
                text = stringResource(resource = Res.string.welcome_sample_steps),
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
        modifier = Modifier
            .padding(top = NotekeaDimensions.SpacingS)
            .fillMaxWidth()
            .background(color = colors.primaryContainer, shape = MaterialTheme.shapes.small)
            .padding(all = NotekeaDimensions.SpacingM),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        Icon(
            imageVector = NotekeaIcons.Chat,
            contentDescription = null,
            modifier = Modifier.size(size = NotekeaDimensions.IconSize),
            tint = colors.onPrimaryContainer
        )

        Column {
            Text(
                text = stringResource(resource = Res.string.welcome_sample_question),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onPrimaryContainer
            )

            Text(
                text = stringResource(resource = Res.string.welcome_sample_answer),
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
        WelcomeSampleNote(modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp))
    }
}
