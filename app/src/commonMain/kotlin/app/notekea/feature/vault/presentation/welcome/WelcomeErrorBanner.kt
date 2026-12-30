package app.notekea.feature.vault.presentation.welcome

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.feedback.ErrorBanner
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.vault.domain.VaultError
import app.notekea.resources.Res
import app.notekea.resources.error_unexpected
import app.notekea.resources.welcome_recent_locate
import org.jetbrains.compose.resources.stringResource

/** A null error means an unexpected failure. */
@Composable
internal fun WelcomeErrorBanner(
    platformConventions: PlatformConventions,
    onDismiss: () -> Unit,
    onLocate: (missingPath: String) -> Unit,
    error: VaultError?,
    modifier: Modifier = Modifier
) {
    ErrorBanner(
        error?.let {
            vaultErrorMessage(it, platformConventions)
        }
            ?: stringResource(Res.string.error_unexpected),
        modifier,
        onDismiss,
        (error as? VaultError.FolderMissing)?.let { missing ->
            {
                NotekeaButton(
                    stringResource(Res.string.welcome_recent_locate),
                    { onLocate(missing.path) },
                    style = NotekeaButtonStyle.SECONDARY
                )
            }
        }
    )
}
