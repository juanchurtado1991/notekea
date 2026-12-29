package app.notekea.clips.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.clips.domain.ClipStep
import app.notekea.clips.domain.SectionLinks
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaDialogButtons
import app.notekea.core.presentation.designsystem.components.NotekeaFormDialog
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.ErrorBanner
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.components.layout.NotekeaStatusProgress
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.presentation.BrowserOffer
import app.notekea.resources.Res
import app.notekea.resources.clip_cancel
import app.notekea.resources.clip_checking
import app.notekea.resources.clip_clip
import app.notekea.resources.clip_error_address
import app.notekea.resources.clip_error_browser_failed
import app.notekea.resources.clip_error_large
import app.notekea.resources.clip_error_later
import app.notekea.resources.clip_error_local
import app.notekea.resources.clip_error_no_browser
import app.notekea.resources.clip_error_no_sandbox
import app.notekea.resources.clip_error_not_article
import app.notekea.resources.clip_error_offline
import app.notekea.resources.clip_error_refused
import app.notekea.resources.clip_error_slow
import app.notekea.resources.clip_error_write
import app.notekea.resources.clip_explain
import app.notekea.resources.clip_fetching
import app.notekea.resources.clip_levels
import app.notekea.resources.clip_only_page
import app.notekea.resources.clip_section_more
import app.notekea.resources.clip_section_progress
import app.notekea.resources.clip_section_question
import app.notekea.resources.clip_title
import app.notekea.resources.clip_url_hint
import app.notekea.resources.clip_with_all
import app.notekea.resources.clip_with_section
import app.notekea.resources.clip_writing
import org.jetbrains.compose.resources.stringResource

private const val DIALOG_WIDTH_DP = 520
private val DEEPER = listOf(2, 3)

/**
 * "Clip web page…": the address to clip, what clipping does, how far it is (downloading, writing notes, checking them
 * against the article), and why it failed in plain words; Cancel stops it.
 */
@Composable
fun ClipDialog(state: ClipDialogState, onIntent: (ClipIntent) -> Unit) {
    if (!state.isOpen) return

    val clip: @Composable () -> Unit = {
        NotekeaButton(
            stringResource(Res.string.clip_clip),
            { onIntent(ClipIntent.OnClip) },
            enabled = state.canClip
        )
    }

    NotekeaFormDialog(
        stringResource(Res.string.clip_title),
        { onIntent(ClipIntent.OnDismiss) },
        Modifier.width(DIALOG_WIDTH_DP.dp),
        stringResource(Res.string.clip_explain)
    ) {
        NotekeaTextField(
            state.url,
            { onIntent(ClipIntent.OnUrlChange(it)) },
            Modifier.fillMaxWidth(),
            stringResource(Res.string.clip_url_hint),
            onSubmit = { onIntent(ClipIntent.OnClip) }
        )

        state.error?.let { ErrorBanner(messageOf(it)) }

        if (state.error == PageProblem.NO_BROWSER) {
            BrowserOffer({ onIntent(ClipIntent.OnClip) })
        }

        if (state.hasWriteFailed) {
            ErrorBanner(stringResource(Res.string.clip_error_write))
        }

        progressOf(state.step)?.let { NotekeaStatusProgress(it) }

        state.progress?.let {
            NotekeaStatusProgress(
                stringResource(Res.string.clip_section_progress, it.done + 1, it.total)
            )
        }

        state
            .section
            ?.takeIf { state.isAsking }
            ?.let {
                SectionQuestion(it, state.sectionSummary, onIntent)
            }

        NotekeaDialogButtons(
            listOfNotNull(
                {
                    NotekeaButton(
                        stringResource(Res.string.clip_cancel),
                        { onIntent(ClipIntent.OnDismiss) },
                        style = NotekeaButtonStyle.SECONDARY
                    )
                },
                clip.takeIf { !state.isAsking }
            ),
            Modifier.fillMaxWidth()
        )
    }
}

/** "This page links 30 more pages under …/integrations/": only it, or them too. */
@Composable
private fun SectionQuestion(links: SectionLinks, summary: String?, onIntent: (ClipIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        summary?.let {
            NotekeaMutedText(
                it,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Text(
            stringResource(Res.string.clip_section_question, links.urls.size, links.prefix),
            style = MaterialTheme.typography.bodyMedium
        )

        if (links.more > 0) {
            NotekeaMutedText(stringResource(resource = Res.string.clip_section_more, links.more))
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
            NotekeaButton(
                stringResource(Res.string.clip_only_page),
                { onIntent(ClipIntent.OnClipPage) },
                style = NotekeaButtonStyle.TEXT
            )

            NotekeaButton(
                stringResource(resource = Res.string.clip_with_section, links.urls.size),
                { onIntent(ClipIntent.OnClipSection) }
            )

            // The pages those pages link, and the ones they link: how deep is the person's to say.
            if (links.canGoDeeper) {
                DEEPER.forEach { levels ->
                    NotekeaButton(
                        stringResource(Res.string.clip_levels, levels),
                        { onIntent(ClipIntent.OnClipDeep(levels)) },
                        style = NotekeaButtonStyle.SECONDARY
                    )
                }
            }

            if (links.more > 0) {
                NotekeaButton(
                    stringResource(Res.string.clip_with_all, links.urls.size + links.more),
                    { onIntent(ClipIntent.OnClipAll) },
                    style = NotekeaButtonStyle.TEXT
                )
            }
        }
    }
}

@Composable
private fun progressOf(step: ClipStep?): String? = when (step) {
    ClipStep.Fetching -> stringResource(Res.string.clip_fetching)
    is ClipStep.Writing -> stringResource(Res.string.clip_writing)
    ClipStep.Checking -> stringResource(Res.string.clip_checking)
    else -> null
}

@Composable
private fun messageOf(error: PageProblem): String {
    val resource = when (error) {
        PageProblem.BAD_ADDRESS -> Res.string.clip_error_address
        PageProblem.LOCAL_ADDRESS -> Res.string.clip_error_local
        PageProblem.OFFLINE -> Res.string.clip_error_offline
        PageProblem.TOO_SLOW -> Res.string.clip_error_slow
        PageProblem.TOO_LARGE -> Res.string.clip_error_large
        PageProblem.REFUSED -> Res.string.clip_error_refused
        PageProblem.ASKS_LATER -> Res.string.clip_error_later
        PageProblem.NOT_ARTICLE -> Res.string.clip_error_not_article
        PageProblem.NO_BROWSER -> Res.string.clip_error_no_browser
        PageProblem.NO_SANDBOX -> Res.string.clip_error_no_sandbox
        PageProblem.BROWSER_FAILED -> Res.string.clip_error_browser_failed
    }

    return stringResource(resource)
}

@Preview
@Composable
private fun ClipDialogPreview() {
    NotekeaPreviewThemes {
        ClipDialog(
            ClipDialogState(
                true,
                "https://example.com/sleep",
                ClipStep.Checking
            ),
            {}
        )
    }
}
