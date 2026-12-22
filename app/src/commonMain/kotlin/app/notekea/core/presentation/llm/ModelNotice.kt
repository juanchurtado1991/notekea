package app.notekea.core.presentation.llm

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaBadgeNotice
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.model_choose
import app.notekea.resources.model_failed_message
import app.notekea.resources.model_failed_title
import app.notekea.resources.model_memory_message
import app.notekea.resources.model_memory_title
import app.notekea.resources.model_none_message
import app.notekea.resources.model_none_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Why no question can be asked now, in place of the prompt field, with a button to choose a model; shared by the chat
 * and Ask about Settings.
 */
@Composable
fun ModelNotice(
    readiness: ModelReadiness,
    onChooseModel: () -> Unit,
    modifier: Modifier = Modifier
) {
    NotekeaBadgeNotice(
        NotekeaIcons.ChatModel,
        stringResource(modelNoticeTitle(readiness)),
        stringResource(modelNoticeMessage(readiness)),
        modifier,
        stringResource(Res.string.model_choose),
        onChooseModel
    )
}

/** The short title of a [readiness] that cannot ask. */
fun modelNoticeTitle(readiness: ModelReadiness): StringResource = when (readiness) {
    ModelReadiness.NOT_ENOUGH_MEMORY -> Res.string.model_memory_title
    ModelReadiness.FAILED -> Res.string.model_failed_title
    else -> Res.string.model_none_title
}

private fun modelNoticeMessage(readiness: ModelReadiness): StringResource = when (readiness) {
    ModelReadiness.NOT_ENOUGH_MEMORY -> Res.string.model_memory_message
    ModelReadiness.FAILED -> Res.string.model_failed_message
    else -> Res.string.model_none_message
}

@Preview
@Composable
private fun ModelNoticePreview() {
    NotekeaPreviewThemes {
        ModelNotice(
            ModelReadiness.NOT_ENOUGH_MEMORY,
            {},
            Modifier.size(300.dp, 260.dp)
        )
    }
}
