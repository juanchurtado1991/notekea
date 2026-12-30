package app.notekea.core.ui.links

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import app.notekea.core.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.designsystem.platform.LocalLinkOpening
import app.notekea.core.platform.domain.LinkProblem
import app.notekea.core.ui.window.WindowBanner
import app.notekea.resources.Res
import app.notekea.resources.error_link_failed
import app.notekea.resources.error_link_local
import app.notekea.resources.link_question_cancel
import app.notekea.resources.link_question_message
import app.notekea.resources.link_question_open
import app.notekea.resources.link_question_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LinkOpening(viewModel: LinkOpeningViewModel = koinViewModel(), content: @Composable () -> Unit) {
    val state by viewModel.state.collectAsState()

    val open = remember(viewModel) {
        { address: String -> viewModel.onIntent(LinkOpeningIntent.OnOpen(address)) }
    }

    CompositionLocalProvider(LocalLinkOpening provides open, content = content)
    state.asked?.let { LinkQuestion(it, viewModel::onIntent) }
    state.problem?.let { LinkProblemBanner(it) { viewModel.onIntent(LinkOpeningIntent.OnProblemDismiss) } }
}

// The whole address, as a link's words may say another one.
@Composable
private fun LinkQuestion(address: String, onIntent: (LinkOpeningIntent) -> Unit) = NotekeaConfirmDialog(
    stringResource(Res.string.link_question_title),
    stringResource(Res.string.link_question_message, address),
    stringResource(Res.string.link_question_open),
    stringResource(Res.string.link_question_cancel),
    { onIntent(LinkOpeningIntent.OnConfirm) },
    { onIntent(LinkOpeningIntent.OnCancel) },
    isCancelDefault = true
)

@Composable
private fun LinkProblemBanner(problem: LinkProblem, onDismiss: () -> Unit) {
    val message = when (problem) {
        LinkProblem.LOCAL -> Res.string.error_link_local
        LinkProblem.FAILED -> Res.string.error_link_failed
    }

    WindowBanner(stringResource(message), onDismiss)
}
