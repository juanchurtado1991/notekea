package app.notekea.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.ErrorBanner
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegment
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegmentedControl
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSwitch
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.components.layout.NotekeaScrollArea
import app.notekea.core.presentation.designsystem.components.markdown.NotekeaCallout
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopUpButton
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsChoiceRow
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsPage
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsSwitchRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.formatBytes
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.resources.Res
import app.notekea.resources.settings_section_sync
import app.notekea.resources.sync_auto
import app.notekea.resources.sync_auto_explain
import app.notekea.resources.sync_auto_group
import app.notekea.resources.sync_connect
import app.notekea.resources.sync_disconnect
import app.notekea.resources.sync_error_address
import app.notekea.resources.sync_error_auth
import app.notekea.resources.sync_error_failed
import app.notekea.resources.sync_error_interrupted
import app.notekea.resources.sync_error_offline
import app.notekea.resources.sync_interval
import app.notekea.resources.sync_intro
import app.notekea.resources.sync_minutes
import app.notekea.resources.sync_no_vault
import app.notekea.resources.sync_now
import app.notekea.resources.sync_repository_group
import app.notekea.resources.sync_token_hint
import app.notekea.resources.sync_token_label
import app.notekea.resources.sync_token_saved
import app.notekea.resources.sync_too_large
import app.notekea.resources.sync_too_large_title
import app.notekea.resources.sync_url_hint
import app.notekea.resources.sync_url_label
import app.notekea.sync.domain.SyncError
import app.notekea.sync.domain.SyncSettings
import app.notekea.sync.domain.SyncStatus
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val FIELD_WIDTH_DP = 300
private const val PREVIEW_BYTES = 1_400_000_000L

/**
 * Settings → Sync: what it does, the repository's address and token, auto-sync and how often it looks for changes,
 * then Connect, Sync now and Stop syncing; the vault's status beside them and the last error over them.
 */
@Composable
fun SyncSettingsContent(
    state: SyncSettingsState,
    onIntent: (SyncSettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
    spotlight: SettingsSpotlight? = null
) {
    NotekeaSettingsPage(
        stringResource(Res.string.settings_section_sync),
        modifier
    ) {
        if (state.hasVault) {
            Form(state, onIntent, spotlight)
        } else {
            NotekeaMutedText(
                stringResource(Res.string.sync_no_vault),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun Form(
    state: SyncSettingsState,
    onIntent: (SyncSettingsIntent) -> Unit,
    spotlight: SettingsSpotlight?
) {
    state.error?.let { ErrorBanner(messageOf(it)) }

    if (state.isTooLargeForGitHub) TooLarge(state.vaultBytes ?: 0L)

    NotekeaSettingsGroup(
        header = stringResource(Res.string.sync_repository_group),
        rows = listOf(
            {
                NotekeaSpotlight(
                    spotlight?.serialFor(SettingsPlace.SYNC_ADDRESS)
                ) {
                    val label = stringResource(Res.string.sync_url_label)

                    NotekeaSettingsRow(label) {
                        NotekeaTextField(
                            state.url,
                            { onIntent(SyncSettingsIntent.OnUrlChange(it)) },
                            Modifier.width(FIELD_WIDTH_DP.dp),
                            stringResource(Res.string.sync_url_hint)
                        )
                    }
                }
            },
            {
                NotekeaSpotlight(
                    spotlight?.serialFor(SettingsPlace.SYNC_TOKEN)
                ) { Token(state, onIntent) }
            }
        ),
        footnote = stringResource(Res.string.sync_intro)
    )

    NotekeaSettingsGroup(
        header = stringResource(Res.string.sync_auto_group),
        rows = listOf(
            {
                NotekeaSpotlight(
                    spotlight?.serialFor(SettingsPlace.SYNC_AUTO)
                ) {
                    AutoSync(
                        state.isAuto,
                        { onIntent(SyncSettingsIntent.OnAutoToggle) }
                    )
                }
            },
            {
                NotekeaSpotlight(
                    spotlight?.serialFor(SettingsPlace.SYNC_INTERVAL)
                ) { Interval(state, onIntent) }
            }
        )
    )

    NotekeaSpotlight(
        spotlight?.serialFor(SettingsPlace.SYNC_CONNECT)
    ) { Actions(state, onIntent) }
}

@Composable
private fun Token(state: SyncSettingsState, onIntent: (SyncSettingsIntent) -> Unit) {
    val saved = stringResource(resource = Res.string.sync_token_saved).takeIf { state.hasToken }

    NotekeaSettingsRow(
        stringResource(Res.string.sync_token_label),
        detail = saved
    ) {
        NotekeaTextField(
            state.token,
            { onIntent(SyncSettingsIntent.OnTokenChange(it)) },
            Modifier.width(FIELD_WIDTH_DP.dp),
            stringResource(Res.string.sync_token_hint),
            isSecret = true,
            onSubmit = { onIntent(SyncSettingsIntent.OnConnect) }
        )
    }
}

// Only for a GitHub remote, typed or connected: a vault kept on this computer is never told.
@Composable
private fun TooLarge(bytes: Long) {
    NotekeaCallout(
        stringResource(Res.string.sync_too_large_title),
        NotekeaIcons.CalloutWarning,
        NotekeaColors.warning
    ) {
        Text(
            stringResource(
                resource = Res.string.sync_too_large,
                formatBytes(bytes)
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AutoSync(isAuto: Boolean, onToggle: () -> Unit) {
    val label = stringResource(Res.string.sync_auto)

    NotekeaSettingsSwitchRow(
        label,
        isAuto,
        { onToggle() },
        detail = stringResource(Res.string.sync_auto_explain)
    )
}

@Composable
private fun Interval(state: SyncSettingsState, onIntent: (SyncSettingsIntent) -> Unit) {
    val label = stringResource(Res.string.sync_interval)

    NotekeaSettingsChoiceRow(
        label,
        pluralStringResource(
            Res.plurals.sync_minutes,
            state.intervalMinutes,
            state.intervalMinutes
        ),
        SyncSettings.INTERVALS.map {
            NotekeaMenuItem(
                pluralStringResource(Res.plurals.sync_minutes, it, it),
                { onIntent(SyncSettingsIntent.OnIntervalChoose(it)) },
                isChecked = it == state.intervalMinutes
            )
        }
    )
}

@Composable
private fun Actions(state: SyncSettingsState, onIntent: (SyncSettingsIntent) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotekeaButton(
            stringResource(Res.string.sync_connect),
            { onIntent(SyncSettingsIntent.OnConnect) },
            enabled = state.canConnect
        )

        if (state.isConnected) {
            NotekeaButton(
                stringResource(Res.string.sync_now),
                { onIntent(SyncSettingsIntent.OnSyncNow) },
                style = NotekeaButtonStyle.SECONDARY,
                enabled = !state.isBusy
            )

            NotekeaButton(
                stringResource(Res.string.sync_disconnect),
                { onIntent(SyncSettingsIntent.OnDisconnect) },
                style = NotekeaButtonStyle.TEXT
            )

            SyncStatusItem(
                state.status,
                { onIntent(SyncSettingsIntent.OnSyncNow) }
            )
        }
    }
}

@Composable
private fun messageOf(error: SyncError): String = when (error) {
    SyncError.AuthFailed -> stringResource(Res.string.sync_error_auth)
    SyncError.Offline -> stringResource(Res.string.sync_error_offline)
    SyncError.BadAddress -> stringResource(Res.string.sync_error_address)
    SyncError.Interrupted -> stringResource(Res.string.sync_error_interrupted)
    is SyncError.Failed -> stringResource(resource = Res.string.sync_error_failed, error.message)
}

@Preview
@Composable
private fun SyncSettingsContentPreview() {
    NotekeaPreviewThemes {
        SyncSettingsContent(
            SyncSettingsState(
                true,
                "https://github.com/ana/notes.git",
                hasToken = true,
                isConnected = true,
                status = SyncStatus.UpToDate,
                vaultBytes = PREVIEW_BYTES
            ),
            {}
        )
    }
}
