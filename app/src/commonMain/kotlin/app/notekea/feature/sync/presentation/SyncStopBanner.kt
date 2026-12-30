package app.notekea.feature.sync.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.feedback.ErrorBanner
import app.notekea.resources.Res
import app.notekea.resources.sync_conflict_review
import app.notekea.resources.sync_gone_banner
import app.notekea.resources.sync_large_ok
import app.notekea.resources.sync_token_unkept
import app.notekea.resources.sync_unread_banner
import app.notekea.resources.sync_unreadable_banner
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What a sync waits for, and what its token needs. */
@Composable
fun SyncStopBanner(state: SyncStatusState, onIntent: (SyncStatusIntent) -> Unit, modifier: Modifier = Modifier) {
    state.unreadable?.let {
        ErrorBanner(stringResource(Res.string.sync_unreadable_banner, it.value), modifier)
    }

    if (state.unread.isNotEmpty()) {
        ErrorBanner(stringResource(Res.string.sync_unread_banner, state.unread.joinToString { it.value }), modifier)
    }

    if (state.gone.isNotEmpty()) {
        ErrorBanner(
            pluralStringResource(Res.plurals.sync_gone_banner, state.gone.size, state.gone.size),
            modifier,
            action = {
                NotekeaButton(
                    stringResource(Res.string.sync_conflict_review),
                    { onIntent(SyncStatusIntent.OnGoneShow) },
                    style = NotekeaButtonStyle.TEXT
                )
            }
        )
    }

    if (state.isTokenUnkept) {
        ErrorBanner(
            stringResource(Res.string.sync_token_unkept),
            modifier,
            action = {
                NotekeaButton(
                    stringResource(Res.string.sync_large_ok),
                    { onIntent(SyncStatusIntent.OnTokenDismiss) },
                    style = NotekeaButtonStyle.TEXT
                )
            }
        )
    }
}
