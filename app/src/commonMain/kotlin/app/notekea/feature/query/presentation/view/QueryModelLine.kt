package app.notekea.feature.query.presentation.view

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.layout.NotekeaToolButton
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.ui.llm.modelNoticeAction
import app.notekea.core.ui.llm.modelNoticeTitle
import app.notekea.resources.Res
import app.notekea.resources.query_describe_needs_model
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun QueryModelLine(
    readiness: ModelReadiness,
    onChooseModel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    val reason = when (readiness) {
        ModelReadiness.NOT_ENOUGH_MEMORY, ModelReadiness.MODEL_TOO_LARGE, ModelReadiness.FAILED -> {
            modelNoticeTitle(readiness)
        }

        else -> {
            Res.string.query_describe_needs_model
        }
    }

    Row(
        modifier
            .border(
                width = NotekeaDimensions.BorderWidth,
                color = colors.outlineVariant,
                shape = MaterialTheme.shapes.medium
            ).padding(NotekeaDimensions.SpacingS),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        Icon(
            NotekeaIcons.ChatModel,
            null,
            Modifier.size(NotekeaDimensions.IconSize),
            colors.onSurfaceVariant
        )

        NotekeaMutedText(
            stringResource(reason),
            Modifier.weight(1f),
            maxLines = 1
        )

        NotekeaToolButton(
            NotekeaIcons.ChatModel,
            stringResource(modelNoticeAction(readiness)),
            onChooseModel,
            colors.primary
        )
    }
}
