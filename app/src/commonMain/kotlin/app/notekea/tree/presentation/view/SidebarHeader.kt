package app.notekea.tree.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaTooltip
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.displayPath
import app.notekea.core.presentation.platform.label
import app.notekea.resources.Res
import app.notekea.resources.tree_collapse_all
import app.notekea.resources.tree_expand_all
import app.notekea.resources.tree_minimize
import app.notekea.resources.tree_sort_by_date
import app.notekea.resources.tree_sort_by_name
import app.notekea.resources.tree_sorted_by_date
import app.notekea.resources.tree_sorted_by_name
import app.notekea.tree.domain.TreeSort
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_WIDTH_DP = 260

/**
 * Top of the sidebar: the vault's name, then the sort, expand all, collapse all and minimize, which leaves the tool
 * rail.
 */
@Composable
internal fun SidebarHeader(
    vaultName: String,
    vaultPath: String,
    sort: TreeSort,
    platformConventions: PlatformConventions,
    onIntent: (VaultTreeIntent) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(
            NotekeaDimensions.SpacingM,
            end = NotekeaDimensions.SpacingXs,
            top = NotekeaDimensions.SpacingS
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VaultName(
            vaultName,
            vaultPath,
            platformConventions,
            Modifier.weight(1f)
        )

        SortButton(sort) { onIntent(VaultTreeIntent.OnSortChange(it)) }

        NotekeaIconButton(
            NotekeaIcons.ExpandAll,
            stringResource(Res.string.tree_expand_all),
            { onIntent(VaultTreeIntent.OnExpandAll) }
        )

        NotekeaIconButton(
            NotekeaIcons.CollapseAll,
            stringResource(Res.string.tree_collapse_all),
            { onIntent(VaultTreeIntent.OnCollapseAll) }
        )

        NotekeaIconButton(
            NotekeaIcons.Minimize,
            stringResource(Res.string.tree_minimize),
            { onIntent(VaultTreeIntent.OnSidebarToggle) },
            shortcutHint = platformConventions.toggleSidebarShortcut.label(
                platformConventions.operatingSystem
            )
        )
    }
}

/** Its folder shows in the tooltip, since the status bar already says which vault is open. */
@Composable
private fun VaultName(
    vaultName: String,
    vaultPath: String,
    platformConventions: PlatformConventions,
    modifier: Modifier
) {
    Box(modifier) {
        NotekeaTooltip(
            displayPath(vaultPath, platformConventions)
        ) {
            Text(
                vaultName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Shows the current sort (icon and tooltip) and opens the choices, the current one checked. */
@Composable
private fun SortButton(sort: TreeSort, onSortChange: (TreeSort) -> Unit) {
    val strings = Res.string

    val choices = listOf(TreeSort.NAME, TreeSort.MODIFIED).map { choice ->
        val isByName = choice == TreeSort.NAME

        NotekeaMenuItem(
            stringResource(
                if (isByName) strings.tree_sort_by_name else strings.tree_sort_by_date
            ),
            { onSortChange(choice) },
            isChecked = choice == sort
        )
    }

    val isByName = sort == TreeSort.NAME

    NotekeaMenuButton(
        if (isByName) NotekeaIcons.SortByName else NotekeaIcons.SortByModified,
        stringResource(
            if (isByName) strings.tree_sorted_by_name else strings.tree_sorted_by_date
        ),
        listOf(choices)
    )
}

@Preview
@Composable
private fun SidebarHeaderPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            SidebarHeader(
                TreePreviewData.VAULT_NAME,
                TreePreviewData.VAULT_PATH,
                TreeSort.NAME,
                PreviewPlatformConventions.linux,
                {}
            )
        }
    }
}
