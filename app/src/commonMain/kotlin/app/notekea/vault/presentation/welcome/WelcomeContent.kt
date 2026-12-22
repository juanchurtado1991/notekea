package app.notekea.vault.presentation.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaLogo
import app.notekea.core.presentation.designsystem.components.NotekeaWordmark
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.presentation.designsystem.components.layout.NotekeaScrollArea
import app.notekea.core.presentation.designsystem.components.layout.NotekeaTitleBarBand
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.label
import app.notekea.resources.Res
import app.notekea.resources.welcome_busy
import app.notekea.resources.welcome_create_vault
import app.notekea.resources.welcome_import_vault
import app.notekea.resources.welcome_new_vault_default_name
import app.notekea.resources.welcome_open_folder
import app.notekea.resources.welcome_open_hint
import app.notekea.resources.welcome_tagline
import app.notekea.vault.domain.Vault
import app.notekea.vault.domain.VaultError
import org.jetbrains.compose.resources.stringResource

private const val COLUMN_GAP_DP = 64
private const val COLUMN_MAX_WIDTH_DP = 480
private const val HINT_HEIGHT_DP = 20
private const val PREVIEW_HEIGHT_DP = 640
private const val TWO_COLUMNS_MIN_WIDTH_DP = 820

/**
 * Stateless welcome flow: nothing but the wordmark while the last vault is restored, the open vault once there is one
 * (drawn by [openedVaultContent], which the app provides so this feature does not depend on the notes one, with the
 * error over it when another vault fails to open from it), and otherwise the welcome screen.
 */
@Composable
fun WelcomeContent(
    state: WelcomeState,
    onIntent: (WelcomeIntent) -> Unit,
    openedVaultContent: @Composable (Vault, onSwitchVault: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box {
            val openedVault = state.openedVault

            when {
                state.isLoading -> {
                    NotekeaWordmark(
                        Modifier.align(Alignment.Center)
                    )
                }

                openedVault != null -> {
                    openedVaultContent(openedVault) { onIntent(WelcomeIntent.OnSwitchVaultClick) }
                }

                else -> {
                    // Under macOS's unified title bar the welcome screen's top moves the window (1A).
                    NotekeaTitleBarBand(
                        Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    )

                    WelcomeHome(state, onIntent)
                }
            }

            // A vault that fails to open from the open one (Open folder… and its shortcut) says why over it.
            if (openedVault != null && (state.error != null || state.hasUnexpectedError)) {
                WelcomeErrorBanner(
                    state.platformConventions,
                    { onIntent(WelcomeIntent.OnErrorDismiss) },
                    { onIntent(WelcomeIntent.OnLocateVaultClick(it)) },
                    state.error.takeUnless { state.hasUnexpectedError },
                    Modifier
                        .align(alignment = Alignment.TopCenter)
                        .padding(all = NotekeaDimensions.SpacingL)
                        .widthIn(max = COLUMN_MAX_WIDTH_DP.dp)
                )
            }
        }
    }
}

/**
 * The welcome screen in two columns (one, stacked, in a narrow window): the logo, the actions and any error on the
 * start side; on the end side the recent vaults, or a sample note while there are none.
 */
@Composable
private fun WelcomeHome(state: WelcomeState, onIntent: (WelcomeIntent) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isWide = maxWidth >= TWO_COLUMNS_MIN_WIDTH_DP.dp
        val scrollState = rememberScrollState()

        val page = Modifier
            .fillMaxWidth()
            .heightIn(min = maxHeight)
            .verticalScroll(state = scrollState)
            .padding(
                NotekeaDimensions.SpacingXxl,
                NotekeaDimensions.SpacingXxl
            )

        NotekeaScrollArea(
            scrollState,
            Modifier.fillMaxSize()
        ) {
            if (isWide) {
                Row(
                    page.wrapContentWidth().widthIn(
                        max = (
                            COLUMN_MAX_WIDTH_DP * 2 +
                                COLUMN_GAP_DP
                        ).dp
                    ),
                    Arrangement.spacedBy(
                        COLUMN_GAP_DP.dp,
                        Alignment.CenterHorizontally
                    ),
                    Alignment.CenterVertically
                ) {
                    WelcomeStartColumn(
                        state,
                        onIntent,
                        Modifier.weight(1f)
                    )

                    WelcomeEndColumn(
                        state,
                        onIntent,
                        Modifier.weight(1f)
                    )
                }
            } else {
                Column(
                    page,
                    Arrangement.spacedBy(NotekeaDimensions.SpacingXl)
                ) {
                    WelcomeStartColumn(state, onIntent)
                    WelcomeEndColumn(state, onIntent)
                }
            }
        }
    }
}

/**
 * The logo, the name and the tagline, any error, then Open folder, Create vault and Import or a form, and what Notekea
 * is while there is no recent vault.
 */
@Composable
private fun WelcomeStartColumn(
    state: WelcomeState,
    onIntent: (WelcomeIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.widthIn(max = COLUMN_MAX_WIDTH_DP.dp),
        Arrangement.spacedBy(NotekeaDimensions.SpacingL)
    ) {
        WelcomeHeader()

        val showBanner = state.hasUnexpectedError ||
            (
                state.error != null &&
                    state.newVaultForm == null &&
                    state.importForm == null
            )

        if (showBanner) {
            WelcomeErrorBanner(
                state.platformConventions,
                { onIntent(WelcomeIntent.OnErrorDismiss) },
                { onIntent(WelcomeIntent.OnLocateVaultClick(it)) },
                state.error.takeUnless { state.hasUnexpectedError },
                Modifier.fillMaxWidth()
            )
        }

        WelcomeStart(state, onIntent)

        val isStarting = state.newVaultForm == null && state.importForm == null
        val isFirstLaunch = isStarting && state.recentVaults.isEmpty()

        if (isFirstLaunch) {
            WelcomeFeatures(Modifier.padding(top = NotekeaDimensions.SpacingS))
        }
    }
}

/** The recent vaults, or a sample note while there are none. */
@Composable
private fun WelcomeEndColumn(
    state: WelcomeState,
    onIntent: (WelcomeIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.widthIn(max = COLUMN_MAX_WIDTH_DP.dp)) {
        if (state.recentVaults.isEmpty()) {
            WelcomeSampleNote(Modifier.fillMaxWidth())
        } else {
            RecentVaultsSection(state, onIntent)
        }
    }
}

@Composable
private fun WelcomeHeader() {
    NotekeaLogo()
    NotekeaWordmark()

    Text(
        stringResource(Res.string.welcome_tagline),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun WelcomeStart(state: WelcomeState, onIntent: (WelcomeIntent) -> Unit) {
    val form = state.newVaultForm

    if (form != null) {
        NewVaultPanel(
            form,
            state.platformConventions,
            { onIntent(WelcomeIntent.OnNewVaultNameChange(it)) },
            { onIntent(WelcomeIntent.OnNewVaultLocationClick) },
            { onIntent(WelcomeIntent.OnNewVaultCancel) },
            { onIntent(WelcomeIntent.OnNewVaultConfirm) },
            state.error,
            state.isBusy
        )

        return
    }

    val importForm = state.importForm

    if (importForm != null) {
        ImportVaultPanel(
            importForm,
            state.platformConventions,
            onIntent,
            state.error,
            state.isBusy
        )

        return
    }

    StartActions(state, onIntent)

    StartHint(state.isBusy)
}

@Composable
private fun StartActions(state: WelcomeState, onIntent: (WelcomeIntent) -> Unit) {
    val conventions = state.platformConventions
    val suggestedName = stringResource(Res.string.welcome_new_vault_default_name)

    // One action a line: the main one as a button, the others as links whose words line up with its edge.
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        NotekeaButton(
            stringResource(Res.string.welcome_open_folder),
            { onIntent(WelcomeIntent.OnOpenFolderClick) },
            // The screen's one primary action, taller than a dialog's push button.
            Modifier.heightIn(NotekeaDimensions.ControlHeight),
            enabled = !state.isBusy,
            shortcutHint = conventions.openFolderShortcut.label(
                conventions.operatingSystem
            )
        )

        NotekeaButton(
            stringResource(Res.string.welcome_create_vault),
            { onIntent(WelcomeIntent.OnCreateVaultClick(suggestedName)) },
            Modifier.offset(-NotekeaDimensions.SpacingM),
            NotekeaButtonStyle.TEXT,
            !state.isBusy
        )

        NotekeaButton(
            stringResource(Res.string.welcome_import_vault),
            { onIntent(WelcomeIntent.OnImportClick) },
            Modifier.offset(-NotekeaDimensions.SpacingM),
            NotekeaButtonStyle.TEXT,
            !state.isBusy
        )
    }
}

@Composable
private fun StartHint(isBusy: Boolean) {
    Row(
        Modifier.heightIn(HINT_HEIGHT_DP.dp),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        val busyText = stringResource(Res.string.welcome_busy)
        if (isBusy) NotekeaProgressIndicator(busyText)

        val hint = if (isBusy) busyText else stringResource(Res.string.welcome_open_hint)

        Text(
            hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WelcomeContentPreviewFrame(state: WelcomeState) {
    NotekeaPreviewThemes {
        WelcomeContent(
            state,
            {},
            { vault, _ ->
                Text(
                    vault.name,
                    Modifier.padding(NotekeaDimensions.SpacingXl)
                )
            },
            Modifier.height(PREVIEW_HEIGHT_DP.dp)
        )
    }
}

@Preview
@Composable
private fun WelcomeContentLoadingPreview() {
    WelcomeContentPreviewFrame(WelcomePreviewData.state().copy(isLoading = true))
}

@Preview
@Composable
private fun WelcomeContentNoRecentsPreview() {
    WelcomeContentPreviewFrame(WelcomePreviewData.state())
}

@Preview
@Composable
private fun WelcomeContentRecentsPreview() {
    WelcomeContentPreviewFrame(
        WelcomePreviewData.state().copy(recentVaults = WelcomePreviewData.recentVaults)
    )
}

@Preview
@Composable
private fun WelcomeContentNewVaultPreview() {
    WelcomeContentPreviewFrame(
        WelcomePreviewData.state().copy(
            recentVaults = WelcomePreviewData.recentVaults,
            newVaultForm = WelcomePreviewData.newVaultForm
        )
    )
}

@Preview
@Composable
private fun WelcomeContentPermissionErrorPreview() {
    WelcomeContentPreviewFrame(
        WelcomePreviewData.state().copy(
            recentVaults = WelcomePreviewData.recentVaults,
            error = VaultError.PermissionDenied(WelcomePreviewData.openedVault.path)
        )
    )
}

@Preview
@Composable
private fun WelcomeContentVaultOpenedPreview() {
    WelcomeContentPreviewFrame(
        WelcomePreviewData.state().copy(openedVault = WelcomePreviewData.openedVault)
    )
}

@Preview
@Composable
private fun WelcomeContentBusyPreview() {
    WelcomeContentPreviewFrame(
        WelcomePreviewData.state().copy(
            recentVaults = WelcomePreviewData.recentVaults,
            isBusy = true
        )
    )
}
