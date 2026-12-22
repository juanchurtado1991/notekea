package app.notekea.settings.presentation.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaLogo
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.NotekeaWordmark
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.LocalAppVersion
import app.notekea.resources.Res
import app.notekea.resources.about_copy_diagnostics
import app.notekea.resources.about_diagnostics_copied
import app.notekea.resources.about_diagnostics_failed
import app.notekea.resources.about_tagline
import app.notekea.resources.about_version
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal const val REPOSITORY_URL = "https://github.com/juanchurtado1991/notekea"

private const val PREVIEW_LOGO_SIZE_DP = 64

/** The logo, name, version and tagline, one under the other in the caller's column, in About and Settings → About. */
@Composable
internal fun AboutIdentity(logoSize: Dp) {
    NotekeaLogo(size = logoSize)
    NotekeaWordmark()

    NotekeaMutedText(
        stringResource(Res.string.about_version, LocalAppVersion.current),
        style = MaterialTheme.typography.bodyMedium
    )

    Text(
        stringResource(Res.string.about_tagline),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

/** Copy diagnostics' label, which says once it has copied them or could not. */
internal fun diagnosticsLabelOf(state: AboutState): StringResource = when {
    state.hasCopyFailed -> Res.string.about_diagnostics_failed
    state.isDiagnosticsCopied -> Res.string.about_diagnostics_copied
    else -> Res.string.about_copy_diagnostics
}

@Preview
@Composable
private fun AboutIdentityPreview() {
    NotekeaPreviewThemes {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            AboutIdentity(PREVIEW_LOGO_SIZE_DP.dp)
        }
    }
}
