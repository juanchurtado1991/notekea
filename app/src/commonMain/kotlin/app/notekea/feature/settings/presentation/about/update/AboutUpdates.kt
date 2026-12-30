package app.notekea.feature.settings.presentation.about.update

import androidx.compose.runtime.Composable
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.designsystem.platform.LocalLinkOpening
import app.notekea.feature.settings.domain.update.UpdateCheck
import app.notekea.feature.settings.domain.update.UpdateError
import app.notekea.resources.Res
import app.notekea.resources.about_update_available
import app.notekea.resources.about_update_check
import app.notekea.resources.about_update_checking
import app.notekea.resources.about_update_hint
import app.notekea.resources.about_update_newest
import app.notekea.resources.about_update_no_answer
import app.notekea.resources.about_update_none
import app.notekea.resources.about_update_offline
import app.notekea.resources.about_update_open
import app.notekea.resources.about_updates
import org.jetbrains.compose.resources.stringResource

private const val DOWNLOAD_PAGE = "https://github.com/juanchurtado1991/notekea/releases/latest"

@Composable
internal fun AboutUpdates(state: UpdateState, onIntent: (UpdateIntent) -> Unit) {
    NotekeaSettingsGroup(
        listOf(
            {
                NotekeaSettingsRow(stringResource(Res.string.about_updates), detail = answerOf(state)) {
                    if (state.check is UpdateCheck.Available) OpenPage() else Check(state, onIntent)
                }
            }
        ),
        footnote = stringResource(Res.string.about_update_hint)
    )
}

@Composable
private fun Check(state: UpdateState, onIntent: (UpdateIntent) -> Unit) {
    val label = if (state.isChecking) Res.string.about_update_checking else Res.string.about_update_check

    NotekeaButton(
        stringResource(label),
        { onIntent(UpdateIntent.OnCheck) },
        style = NotekeaButtonStyle.SECONDARY,
        enabled = !state.isChecking
    )
}

@Composable
private fun OpenPage() {
    val openLink = LocalLinkOpening.current

    NotekeaButton(stringResource(Res.string.about_update_open), { openLink(DOWNLOAD_PAGE) })
}

@Composable
private fun answerOf(state: UpdateState): String? = when (val check = state.check) {
    is UpdateCheck.Available -> stringResource(Res.string.about_update_available, check.version.toString())
    UpdateCheck.NonePublished -> stringResource(Res.string.about_update_none)
    UpdateCheck.UpToDate -> stringResource(Res.string.about_update_newest)
    null -> state.error?.let { stringResource(problemOf(it)) }
}

private fun problemOf(error: UpdateError) = when (error) {
    UpdateError.NoAnswer -> Res.string.about_update_no_answer
    UpdateError.Offline -> Res.string.about_update_offline
}
