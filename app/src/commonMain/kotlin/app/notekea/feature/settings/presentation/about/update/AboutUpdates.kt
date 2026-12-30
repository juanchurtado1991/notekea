package app.notekea.feature.settings.presentation.about.update

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.designsystem.platform.LocalLinkOpening
import app.notekea.core.platform.domain.ProjectPages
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

@Composable
internal fun AboutUpdates(state: UpdateState, onIntent: (UpdateIntent) -> Unit) {
    // Always there, so a screen reader hears its answer when it comes.
    val announced = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }

    NotekeaSettingsGroup(
        listOf(
            {
                NotekeaSettingsRow(stringResource(Res.string.about_updates), announced, answerOf(state)) {
                    UpdateButton(state, onIntent)
                }
            }
        ),
        footnote = stringResource(Res.string.about_update_hint)
    )
}

/** One button for the whole check, never disabled: another, or a disabled one, would lose the keyboard's place. */
@Composable
private fun UpdateButton(state: UpdateState, onIntent: (UpdateIntent) -> Unit) {
    val openLink = LocalLinkOpening.current
    val isAvailable = state.check is UpdateCheck.Available

    val label = when {
        isAvailable -> Res.string.about_update_open
        state.isChecking -> Res.string.about_update_checking
        else -> Res.string.about_update_check
    }

    NotekeaButton(
        stringResource(label),
        { if (isAvailable) openLink(ProjectPages.NEWEST_RELEASE) else onIntent(UpdateIntent.OnCheck) },
        style = NotekeaButtonStyle.SECONDARY
    )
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
