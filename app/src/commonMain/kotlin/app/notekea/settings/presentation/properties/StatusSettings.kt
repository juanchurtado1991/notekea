package app.notekea.settings.presentation.properties

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.designsystem.components.NotekeaStatusPill
import app.notekea.core.presentation.designsystem.components.fields.NotekeaPropertyField
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuState
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.properties_status_new
import app.notekea.resources.settings_properties_status_default
import app.notekea.resources.settings_properties_status_remove
import app.notekea.resources.settings_properties_status_start
import app.notekea.resources.settings_properties_statuses
import app.notekea.resources.settings_properties_statuses_hint
import org.jetbrains.compose.resources.stringResource

private const val NEW_STATUS_WIDTH_DP = 120

/**
 * The statuses the status property offers, in their order (design E, 2026-12-14): pills in their colors, the one new
 * notes start at starred; a click on one makes it the start one or removes it, and a new one is typed at the end.
 */
@Composable
internal fun StatusesGroup(
    preferences: PropertyPreferences,
    onIntent: (PropertySettingsIntent) -> Unit
) {
    NotekeaSettingsGroup(
        header = stringResource(resource = Res.string.settings_properties_statuses),
        footnote = stringResource(resource = Res.string.settings_properties_statuses_hint),
        rows = listOf {
            FlowRow(
                modifier = Modifier.padding(all = NotekeaDimensions.SpacingM),
                horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
                verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
            ) {
                preferences.statuses.forEachIndexed { index, status ->
                    StatusChip(
                        status = status,
                        index = index,
                        isStart = status == preferences.startStatus,
                        onIntent = onIntent
                    )
                }

                // Made again for each status added, so the field is empty for the next one.
                key(preferences.statuses) {
                    NotekeaPropertyField(
                        value = "",
                        onCommit = { added(status = it, onIntent = onIntent) },
                        modifier = Modifier.width(width = NEW_STATUS_WIDTH_DP.dp),
                        placeholder = stringResource(resource = Res.string.properties_status_new)
                    )
                }
            }
        }
    )
}

// A name typed in the new status field joins the statuses; an empty one adds nothing.
private fun added(status: String, onIntent: (PropertySettingsIntent) -> Unit) {
    if (status.isNotBlank()) onIntent(PropertySettingsIntent.OnStatusAdd(status = status))
}

@Composable
private fun StatusChip(
    status: String,
    index: Int,
    isStart: Boolean,
    onIntent: (PropertySettingsIntent) -> Unit
) {
    val removeLabel =
        stringResource(resource = Res.string.settings_properties_status_remove, status)

    val items = listOf(
        listOf(
            NotekeaMenuItem(
                label = stringResource(resource = Res.string.settings_properties_status_start),
                onClick = { onIntent(PropertySettingsIntent.OnStatusDefault(status = status)) },
                icon = NotekeaIcons.StartChoice,
                enabled = !isStart
            )
        ),
        listOf(
            NotekeaMenuItem(
                label = removeLabel,
                onClick = { onIntent(PropertySettingsIntent.OnStatusRemove(status = status)) },
                icon = NotekeaIcons.Delete,
                isDestructive = true
            )
        )
    )

    StatusMenuPill(status = status, index = index, sections = items, isStarred = isStart)
}

/** The status new notes start at, in the Status card; a click picks another. */
@Composable
internal fun StartStatusPill(
    preferences: PropertyPreferences,
    onIntent: (PropertySettingsIntent) -> Unit
) {
    val start = preferences.startStatus

    val choices = preferences.statuses.map { status ->
        NotekeaMenuItem(
            label = status,
            onClick = { onIntent(PropertySettingsIntent.OnStatusDefault(status = status)) },
            isChecked = status == start
        )
    }

    StatusMenuPill(
        status = start,
        index = preferences.statuses.indexOf(start),
        sections = listOf(choices),
        label = stringResource(resource = Res.string.settings_properties_status_default)
    )
}

@Composable
private fun StatusMenuPill(
    status: String,
    index: Int,
    sections: List<List<NotekeaMenuItem>>,
    isStarred: Boolean = false,
    label: String = status
) {
    val menuState = remember { NotekeaContextMenuState() }

    val belowPill = with(LocalDensity.current) {
        Offset(
            x = 0f,
            y = NotekeaDimensions.MenuItemHeight.toPx()
        )
    }

    NotekeaContextMenuArea(sections = sections, state = menuState, takesFocus = false) {
        Row(
            modifier = Modifier
                .clickable(onClickLabel = label, role = Role.DropdownList) {
                    menuState.open(at = belowPill)
                }
                .pointerHoverIcon(icon = PointerIcon.Hand),
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isStarred) {
                Icon(
                    imageVector = NotekeaIcons.StartChoice,
                    contentDescription = null,
                    modifier = Modifier.size(size = NotekeaDimensions.BadgeIconSize),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            NotekeaStatusPill(
                text = status,
                color = NotekeaColors.statusAt(index = index)
            )
        }
    }
}

@Preview
@Composable
private fun StatusesGroupPreview() {
    NotekeaPreviewThemes { StatusesGroup(preferences = PropertyPreferences(), onIntent = {}) }
}

@Preview
@Composable
private fun StartStatusPillPreview() {
    NotekeaPreviewThemes { StartStatusPill(preferences = PropertyPreferences(), onIntent = {}) }
}
