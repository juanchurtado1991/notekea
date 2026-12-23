package app.notekea.core.presentation.platform

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import app.notekea.core.platform.domain.LinkProblem
import app.notekea.core.presentation.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.presentation.designsystem.components.feedback.ErrorBanner
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.error_link_failed
import app.notekea.resources.error_link_local
import app.notekea.resources.link_question_cancel
import app.notekea.resources.link_question_message
import app.notekea.resources.link_question_open
import app.notekea.resources.link_question_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val BANNER_MAX_WIDTH_DP = 640
private const val PREVIEW_ADDRESS = "zotero://select/library/items/ABCD1234"
private const val PREVIEW_TEXT = "A note with links"

/**
 * [content], the whole window, whose links open with the system's apps; one that cannot be opened is said over it, and
 * one for an app Notekea does not know is asked about first.
 */
@Composable
fun LinkOpening(
    viewModel: LinkOpeningViewModel = koinViewModel(),
    content: @Composable () -> Unit
) {
    val state by viewModel.state.collectAsState()

    val open = remember(viewModel) {
        { address: String -> viewModel.onIntent(LinkOpeningIntent.OnOpen(address)) }
    }

    CompositionLocalProvider(LocalLinkOpening provides open, content = content)
    state.asked?.let { LinkQuestion(it, viewModel::onIntent) }
    state.problem?.let { LinkProblemBanner(it) { viewModel.onIntent(LinkOpeningIntent.OnProblemDismiss) } }
}

// The address whole, as a link's words may say another one.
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

// A popup, so it is over a dialog whose link it is about; it takes no keyboard from what is being written.
@Composable
private fun LinkProblemBanner(problem: LinkProblem, onDismiss: () -> Unit) {
    val message = when (problem) {
        LinkProblem.LOCAL -> Res.string.error_link_local
        LinkProblem.FAILED -> Res.string.error_link_failed
    }

    Popup(Alignment.TopCenter) {
        ErrorBanner(
            stringResource(message),
            Modifier.padding(NotekeaDimensions.SpacingL).widthIn(max = BANNER_MAX_WIDTH_DP.dp),
            onDismiss
        )
    }
}

@Preview
@Composable
private fun LinkOpeningPreview() {
    NotekeaPreviewThemes {
        Text(PREVIEW_TEXT)
        LinkProblemBanner(LinkProblem.LOCAL) {}
    }
}

@Preview
@Composable
private fun LinkQuestionPreview() {
    NotekeaPreviewThemes { LinkQuestion(PREVIEW_ADDRESS) {} }
}
