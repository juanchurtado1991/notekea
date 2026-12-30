package app.notekea.feature.settings.presentation.about

import androidx.compose.runtime.Composable
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.designsystem.platform.LocalLinkOpening
import app.notekea.core.platform.domain.ProjectPages
import app.notekea.resources.Res
import app.notekea.resources.settings_about_report
import app.notekea.resources.settings_about_report_copied
import app.notekea.resources.settings_about_report_failed
import app.notekea.resources.settings_about_report_hint
import app.notekea.resources.settings_about_report_open
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource


@Composable
internal fun ReportProblem(state: AboutState, onIntent: (AboutIntent) -> Unit) {
    val openLink = LocalLinkOpening.current

    NotekeaSettingsRow(
        stringResource(Res.string.settings_about_report),
        detail = stringResource(reportDetailOf(state))
    ) {
        NotekeaButton(
            stringResource(Res.string.settings_about_report_open),
            {
                onIntent(AboutIntent.OnReportProblem)
                openLink(ProjectPages.PROBLEM_FORM)
            },
            style = NotekeaButtonStyle.SECONDARY
        )
    }
}

private fun reportDetailOf(state: AboutState): StringResource = when {
    state.hasReportCopyFailed -> Res.string.settings_about_report_failed
    state.isReportCopied -> Res.string.settings_about_report_copied
    else -> Res.string.settings_about_report_hint
}
