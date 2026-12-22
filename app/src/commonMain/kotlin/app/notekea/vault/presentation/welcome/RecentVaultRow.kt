package app.notekea.vault.presentation.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.time.ElapsedTime
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaListItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.elapsedTimeText
import app.notekea.core.presentation.platform.displayPath
import app.notekea.resources.Res
import app.notekea.resources.welcome_recent_locate
import app.notekea.resources.welcome_recent_missing
import app.notekea.resources.welcome_recent_open
import app.notekea.resources.welcome_recent_remove
import app.notekea.vault.domain.RecentVaultStatus
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_WIDTH_DP = 520

/**
 * A recent vault: its name, its folder as users write it ("~/Notes") and when it was last opened. A vault whose
 * folder is gone is muted and offers "Locate…" and "Remove" instead of failing when clicked. Its menu offers the same,
 * and any recent vault can be removed from it.
 */
@Composable
internal fun RecentVaultRow(
    recentVault: RecentVaultStatus,
    platformConventions: PlatformConventions,
    onOpen: () -> Unit,
    onLocate: () -> Unit,
    onRemove: () -> Unit,
    enabled: Boolean = true
) {
    val path = recentVault.vault.path

    NotekeaContextMenuArea(
        recentVaultMenu(
            recentVault.isMissing,
            enabled,
            onOpen,
            onLocate,
            onRemove
        )
    ) {
        val supportingText = if (recentVault.isMissing) {
            stringResource(Res.string.welcome_recent_missing)
        } else {
            displayPath(path, platformConventions)
        }

        NotekeaListItem(
            recentVault.vault.name,
            onOpen,
            supportingText = supportingText,
            enabled = enabled && !recentVault.isMissing,
            onClickLabel = stringResource(Res.string.welcome_recent_open),
            trailingContent = {
                if (recentVault.isMissing) {
                    MissingVaultActions(enabled, onLocate, onRemove)
                } else {
                    Text(
                        elapsedTimeText(recentVault.lastOpened),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }
}

/** Open, or Locate… for a vault whose folder is gone, then Remove. */
@Composable
private fun recentVaultMenu(
    isMissing: Boolean,
    enabled: Boolean,
    onOpen: () -> Unit,
    onLocate: () -> Unit,
    onRemove: () -> Unit
): List<List<NotekeaMenuItem>> {
    val open = NotekeaMenuItem(
        stringResource(Res.string.welcome_recent_open),
        onOpen,
        enabled = enabled
    )

    val locate = NotekeaMenuItem(
        stringResource(Res.string.welcome_recent_locate),
        onLocate,
        enabled = enabled
    )

    val remove = NotekeaMenuItem(
        stringResource(Res.string.welcome_recent_remove),
        onRemove,
        enabled = enabled
    )

    return listOf(listOf(if (isMissing) locate else open), listOf(remove))
}

@Composable
private fun MissingVaultActions(enabled: Boolean, onLocate: () -> Unit, onRemove: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotekeaButton(
            stringResource(Res.string.welcome_recent_remove),
            onRemove,
            style = NotekeaButtonStyle.TEXT,
            enabled = enabled
        )

        NotekeaButton(
            stringResource(Res.string.welcome_recent_locate),
            onLocate,
            style = NotekeaButtonStyle.SECONDARY,
            enabled = enabled
        )
    }
}

@Preview
@Composable
private fun RecentVaultRowPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            WelcomePreviewData.recentVaults.forEach {
                RecentVaultRow(
                    it,
                    WelcomePreviewData.platformConventions,
                    {},
                    {},
                    {}
                )
            }
        }
    }
}
