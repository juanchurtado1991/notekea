package app.notekea.settings.presentation.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaCloseButton
import app.notekea.core.presentation.designsystem.components.NotekeaDialog
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.NotekeaKeycaps
import app.notekea.core.presentation.designsystem.components.NotekeaLogo
import app.notekea.core.presentation.designsystem.components.NotekeaWordmark
import app.notekea.core.presentation.designsystem.components.layout.NotekeaScrollArea
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.LocalAppVersion
import app.notekea.core.presentation.platform.keys
import app.notekea.resources.Res
import app.notekea.resources.about_close
import app.notekea.resources.about_copy_diagnostics
import app.notekea.resources.about_diagnostics_copied
import app.notekea.resources.about_diagnostics_failed
import app.notekea.resources.about_github
import app.notekea.resources.about_shortcuts_title
import app.notekea.resources.about_tagline
import app.notekea.resources.about_version
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val DIALOG_HEIGHT_DP = 520
private const val DIALOG_WIDTH_DP = 780
private const val GROUP_LETTER_SPACING_SP = 0.8
private const val IDENTITY_TINT_ALPHA = 0.5f
private const val IDENTITY_WIDTH_DP = 260
private const val LOGO_SIZE_DP = 88
private const val REPOSITORY_URL = "https://github.com/juanchurtado1991/notekea"

/**
 * About Notekea: on the left the logo, the name, the version and the tagline, with links to the project on GitHub and
 * Copy diagnostics, for a tester's report; on the right every keyboard shortcut on this platform, as keycaps, in groups
 * from the most used ([AboutShortcuts]). Esc, a click outside or ✕ closes it ([onDismiss]).
 */
@Composable
fun AboutDialog(
    platformConventions: PlatformConventions,
    onDismiss: () -> Unit,
    viewModel: AboutViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()

    NotekeaDialog(
        onDismiss,
        Modifier.size(DIALOG_WIDTH_DP.dp, DIALOG_HEIGHT_DP.dp)
    ) {
        AboutContent(
            platformConventions,
            state,
            viewModel::onIntent,
            onDismiss
        )
    }
}

@Composable
private fun AboutContent(
    platformConventions: PlatformConventions,
    state: AboutState,
    onIntent: (AboutIntent) -> Unit,
    onDismiss: () -> Unit
) {
    Row {
        Identity(state, onIntent)

        Column(Modifier.weight(weight = 1f).padding(NotekeaDimensions.SpacingXl)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.about_shortcuts_title),
                    Modifier.weight(1f),
                    style = MaterialTheme
                        .typography
                        .titleSmall
                        .copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                NotekeaCloseButton(
                    stringResource(Res.string.about_close),
                    onDismiss
                )
            }

            ShortcutList(platformConventions)
        }
    }
}

/** The logo, the name, the version, the tagline, GitHub and Copy diagnostics, on a soft column. */
@Composable
private fun Identity(state: AboutState, onIntent: (AboutIntent) -> Unit) {
    Column(
        Modifier
            .width(width = IDENTITY_WIDTH_DP.dp)
            .fillMaxHeight()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(IDENTITY_TINT_ALPHA)
            ).padding(NotekeaDimensions.SpacingXl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            NotekeaDimensions.SpacingS,
            Alignment.CenterVertically
        )
    ) {
        NotekeaLogo(size = LOGO_SIZE_DP.dp)
        NotekeaWordmark()

        Text(
            stringResource(Res.string.about_version, LocalAppVersion.current),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            stringResource(Res.string.about_tagline),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        IdentityButtons(state, onIntent)
    }
}

/** GitHub, and Copy diagnostics, which says once it has copied them. */
@Composable
private fun IdentityButtons(state: AboutState, onIntent: (AboutIntent) -> Unit) {
    val uriHandler = LocalUriHandler.current

    NotekeaButton(
        stringResource(Res.string.about_github),
        { uriHandler.openUri(REPOSITORY_URL) },
        style = NotekeaButtonStyle.SECONDARY
    )

    val labelResource = when {
        state.hasCopyFailed -> Res.string.about_diagnostics_failed
        state.isDiagnosticsCopied -> Res.string.about_diagnostics_copied
        else -> Res.string.about_copy_diagnostics
    }

    NotekeaButton(
        stringResource(labelResource),
        { onIntent(AboutIntent.OnCopyDiagnostics) },
        style = NotekeaButtonStyle.SECONDARY
    )
}

/** Every group of shortcuts, scrolling with a scrollbar when they do not fit. */
@Composable
private fun ShortcutList(platformConventions: PlatformConventions) {
    val operatingSystem = platformConventions.operatingSystem
    val scrollState = rememberScrollState()

    NotekeaScrollArea(
        scrollState,
        Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(state = scrollState)
                .padding(end = NotekeaDimensions.SpacingM),
            Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
        ) {
            AboutShortcuts.groups(conventions = platformConventions).forEach { group ->
                Text(
                    stringResource(group.title).uppercase(),
                    Modifier.padding(top = NotekeaDimensions.SpacingS),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = GROUP_LETTER_SPACING_SP.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                group.shortcuts.forEach {
                    ShortcutRow(
                        it,
                        it.shortcut.keys(operatingSystem)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutRow(shortcut: AboutShortcut, keys: List<String>) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(shortcut.label),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        NotekeaKeycaps(keys)
    }
}

@Preview
@Composable
private fun AboutDialogPreview() {
    NotekeaPreviewThemes {
        Box(
            Modifier.size(DIALOG_WIDTH_DP.dp, DIALOG_HEIGHT_DP.dp)
        ) {
            AboutContent(
                PreviewPlatformConventions.linux,
                AboutState(),
                {},
                {}
            )
        }
    }
}
