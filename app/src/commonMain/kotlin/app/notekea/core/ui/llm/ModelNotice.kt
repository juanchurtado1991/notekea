package app.notekea.core.ui.llm

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.designsystem.components.feedback.NotekeaBadgeNotice
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.resources.Res
import app.notekea.resources.model_choose
import app.notekea.resources.model_failed_message
import app.notekea.resources.model_failed_title
import app.notekea.resources.model_memory_message
import app.notekea.resources.model_memory_title
import app.notekea.resources.model_none_message
import app.notekea.resources.model_none_title
import app.notekea.resources.model_see_memory
import app.notekea.resources.model_too_large_message
import app.notekea.resources.model_too_large_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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
        stringResource(modelNoticeAction(readiness)),
        onChooseModel
    )
}

fun modelNoticeTitle(readiness: ModelReadiness): StringResource = when (readiness) {
    ModelReadiness.NOT_ENOUGH_MEMORY -> Res.string.model_memory_title
    ModelReadiness.MODEL_TOO_LARGE -> Res.string.model_too_large_title
    ModelReadiness.FAILED -> Res.string.model_failed_title
    else -> Res.string.model_none_title
}

fun modelNoticeAction(readiness: ModelReadiness): StringResource = when (readiness) {
    ModelReadiness.NOT_ENOUGH_MEMORY -> Res.string.model_see_memory
    else -> Res.string.model_choose
}

private fun modelNoticeMessage(readiness: ModelReadiness): StringResource = when (readiness) {
    ModelReadiness.NOT_ENOUGH_MEMORY -> Res.string.model_memory_message
    ModelReadiness.MODEL_TOO_LARGE -> Res.string.model_too_large_message
    ModelReadiness.FAILED -> Res.string.model_failed_message
    else -> Res.string.model_none_message
}
