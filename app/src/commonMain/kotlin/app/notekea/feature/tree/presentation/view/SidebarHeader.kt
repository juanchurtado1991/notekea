package app.notekea.feature.tree.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import app.notekea.core.designsystem.components.NotekeaIconButton
import app.notekea.core.designsystem.components.feedback.NotekeaTooltip
import app.notekea.core.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.ui.files.displayPath
import app.notekea.core.ui.shortcuts.label
import app.notekea.feature.tree.domain.tree.TreeSort
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import app.notekea.resources.Res
import app.notekea.resources.tree_collapse_all
import app.notekea.resources.tree_expand_all
import app.notekea.resources.tree_minimize
import app.notekea.resources.tree_sort_by_date
import app.notekea.resources.tree_sort_by_name
import app.notekea.resources.tree_sorted_by_date
import app.notekea.resources.tree_sorted_by_name
import org.jetbrains.compose.resources.stringResource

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
            shortcutHint = platformConventions.toggleSidebarShortcut.label(platformConventions.operatingSystem)
        )
    }
}

@Composable
private fun VaultName(
    vaultName: String,
    vaultPath: String,
    platformConventions: PlatformConventions,
    modifier: Modifier
) {
    Box(modifier) {
        NotekeaTooltip(displayPath(vaultPath, platformConventions)) {
            Text(
                vaultName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SortButton(sort: TreeSort, onSortChange: (TreeSort) -> Unit) {
    val strings = Res.string

    val choices = listOf(TreeSort.NAME, TreeSort.MODIFIED).map { choice ->
        val isByName = choice == TreeSort.NAME

        NotekeaMenuItem(
            stringResource(if (isByName) strings.tree_sort_by_name else strings.tree_sort_by_date),
            { onSortChange(choice) },
            isChecked = choice == sort
        )
    }

    val isByName = sort == TreeSort.NAME

    NotekeaMenuButton(
        if (isByName) NotekeaIcons.SortByName else NotekeaIcons.SortByModified,
        stringResource(if (isByName) strings.tree_sorted_by_name else strings.tree_sorted_by_date),
        listOf(choices)
    )
}
