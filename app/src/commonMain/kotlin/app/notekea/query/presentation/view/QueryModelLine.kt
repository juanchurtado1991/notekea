package app.notekea.query.presentation.view

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.llm.modelNoticeTitle
import app.notekea.resources.Res
import app.notekea.resources.model_choose
import app.notekea.resources.query_describe_needs_model
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_WIDTH_DP = 640

/**
 * In place of "Describe what you want" while the model cannot answer ([readiness]): one quiet line that says why, in
 * the field's outline, with Choose a model ([onChooseModel]). The rules under Filters still work without a model.
 */
@Composable
internal fun QueryModelLine(
    readiness: ModelReadiness,
    onChooseModel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    val reason = when (readiness) {
        ModelReadiness.NOT_ENOUGH_MEMORY, ModelReadiness.FAILED -> {
            modelNoticeTitle(readiness = readiness)
        }

        else -> {
            Res.string.query_describe_needs_model
        }
    }

    Row(
        modifier = modifier
            .border(
                width = NotekeaDimensions.BorderWidth,
                color = colors.outlineVariant,
                shape = MaterialTheme.shapes.medium
            )
            .padding(all = NotekeaDimensions.SpacingS),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = NotekeaIcons.ChatModel,
            contentDescription = null,
            modifier = Modifier.size(size = NotekeaDimensions.IconSize),
            tint = colors.onSurfaceVariant
        )

        Text(
            text = stringResource(resource = reason),
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        NotekeaToolButton(
            icon = NotekeaIcons.ChatModel,
            text = stringResource(resource = Res.string.model_choose),
            onClick = onChooseModel,
            tint = colors.primary
        )
    }
}

@Preview
@Composable
private fun QueryModelLinePreview() {
    NotekeaPreviewThemes {
        QueryModelLine(
            readiness = ModelReadiness.NOT_ENOUGH_MEMORY,
            onChooseModel = {},
            modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp)
        )
    }
}
