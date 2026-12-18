package app.notekea.editor.presentation.properties

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.presentation.PropertyValueEditor
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.fields.NotekeaPropertyField
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuState
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.PropertyChoices
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.resources.Res
import app.notekea.resources.properties_add
import app.notekea.resources.properties_key_label
import app.notekea.resources.properties_remove
import app.notekea.resources.properties_show_source
import org.jetbrains.compose.resources.stringResource

private const val HOVER_ALPHA = 0.05f
private const val KEY_WIDTH_DP = 150

/**
 * One property, quiet as a line of text: its type's icon and name (muted, renamed in place), its value edited in
 * place, and a − that removes it, shown while the pointer is on the row or always with [isRemoveShown] (a popover).
 */
@Composable
internal fun PropertyRow(
    property: NoteProperty,
    keys: List<String>,
    statuses: List<String>,
    onIntent: (EditorIntent) -> Unit,
    today: CalendarDate?,
    keyWidth: Dp = KEY_WIDTH_DP.dp,
    isRemoveShown: Boolean = false
) {
    val hover = remember { MutableInteractionSource() }

    val isHovered by hover.collectIsHoveredAsState()

    RowFrame(
        isHighlighted = isHovered,
        modifier = Modifier.fillMaxWidth().hoverable(interactionSource = hover)
    ) {
        PropertyKey(property = property, keys = keys, width = keyWidth, onIntent = onIntent)

        Box(
            modifier = Modifier
                .weight(weight = 1f)
                .heightIn(min = NotekeaDimensions.CompactControlSize)
                .padding(start = NotekeaDimensions.SpacingXs),
            contentAlignment = Alignment.CenterStart
        ) {
            val status = (property.value as? PropertyValue.Text)?.text

            if (status != null && KnownProperty.isStatus(key = property.key)) {
                StatusValue(
                    key = property.key,
                    status = status,
                    statuses = statuses,
                    onIntent = onIntent
                )
            } else {
                PropertyValueEditor(
                    property = property,
                    change = {
                        onIntent(
                            PropertyIntent.OnValueChange(key = property.key, value = it)
                        )
                    },
                    today = today
                )
            }
        }

        NotekeaIconButton(
            icon = NotekeaIcons.RemoveRow,
            label = stringResource(resource = Res.string.properties_remove),
            onClick = { onIntent(PropertyIntent.OnRemove(key = property.key)) },
            modifier = Modifier.alpha(alpha = if (isHovered || isRemoveShown) 1f else 0f),
            takesFocus = false
        )
    }
}

/**
 * A property's row: at least a menu row high (a chip's height when [isCompact]), with rounded corners, highlighted
 * while [isHighlighted].
 */
@Composable
private fun RowFrame(
    isHighlighted: Boolean,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.small

    val minHeight = if (isCompact) {
        NotekeaDimensions.CompactControlSize
    } else {
        NotekeaDimensions.MenuItemHeight
    }

    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = HOVER_ALPHA)

    Row(
        modifier = modifier
            .heightIn(
                min = minHeight
            )
            .clip(shape = shape)
            .background(
                color = if (isHighlighted) highlight else Color.Transparent,
                shape = shape
            )
            .padding(horizontal = NotekeaDimensions.SpacingXs),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/** The type's icon and the property's name in the muted color, renamed in place. */
@Composable
private fun PropertyKey(
    property: NoteProperty,
    keys: List<String>,
    width: Dp,
    onIntent: (EditorIntent) -> Unit
) {
    Row(
        modifier = Modifier
            .width(width = width)
            .heightIn(min = NotekeaDimensions.CompactControlSize),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = PropertyIcons.of(property = property),
            contentDescription = null,
            modifier = Modifier.padding(
                start = NotekeaDimensions.SpacingXs
            ).size(size = NotekeaDimensions.IconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(modifier = Modifier.padding(horizontal = NotekeaDimensions.SpacingXs)) {
            NotekeaPropertyField(
                value = property.key,
                onCommit = {
                    onIntent(
                        PropertyIntent.OnRename(from = property.key, to = it)
                    )
                },
                placeholder = stringResource(resource = Res.string.properties_key_label),
                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                isValid = {
                    PropertyKeys.isValid(key = it, existing = keys, renaming = property.key)
                }
            )
        }
    }
}

/**
 * "Add property" at the end of the chips; its menu offers the properties Notekea knows and the custom ones, then Show
 * source, which shows the properties as the YAML written in the note.
 */
@Composable
internal fun AddPropertyRow(
    choices: PropertyChoices,
    onIntent: (EditorIntent) -> Unit,
    onSourceShow: () -> Unit
) {
    val menuState = remember { NotekeaContextMenuState() }

    val hover = remember { MutableInteractionSource() }

    val isHovered by hover.collectIsHoveredAsState()

    val belowRow = with(LocalDensity.current) {
        Offset(
            x = 0f,
            y = NotekeaDimensions.CompactControlSize.toPx()
        )
    }

    val accent = MaterialTheme.colorScheme.primary

    NotekeaContextMenuArea(
        sections = addPropertySections(
            keys = choices.keys,
            custom = choices.custom,
            onIntent = onIntent
        ) + listOf(listOf(sourceItem(onSourceShow = onSourceShow))),
        state = menuState,
        takesFocus = false
    ) {
        RowFrame(
            isHighlighted = isHovered,
            isCompact = true,
            modifier = Modifier
                .hoverable(interactionSource = hover)
                .focusProperties { canFocus = false }
                .clickable(role = Role.Button) { menuState.open(at = belowRow) }
                .pointerHoverIcon(icon = PointerIcon.Hand)
        ) {
            Icon(
                imageVector = NotekeaIcons.AddRow,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = NotekeaDimensions.SpacingXs)
                    .size(size = NotekeaDimensions.IconSize),
                tint = accent
            )

            Text(
                text = stringResource(resource = Res.string.properties_add),
                modifier = Modifier.padding(horizontal = NotekeaDimensions.SpacingS),
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
    }
}

/** Show source, the last item of Add property's menu. */
@Composable
private fun sourceItem(onSourceShow: () -> Unit) = NotekeaMenuItem(
    label = stringResource(resource = Res.string.properties_show_source),
    onClick = onSourceShow,
    icon = NotekeaIcons.Source
)

@Preview
@Composable
private fun PropertyRowPreview() {
    NotekeaPreviewThemes {
        Column(modifier = Modifier.width(width = PREVIEW_ROWS_WIDTH_DP.dp)) {
            EditorPreviewData.typedProperties.properties.forEach { property ->
                PropertyRow(
                    property,
                    keys = emptyList(),
                    today = null,
                    statuses = emptyList(),
                    onIntent = {}
                )
            }
        }
    }
}

@Preview
@Composable
private fun AddPropertyRowPreview() {
    NotekeaPreviewThemes {
        Column(modifier = Modifier.width(width = PREVIEW_ROWS_WIDTH_DP.dp)) {
            AddPropertyRow(choices = PropertyChoices(), onIntent = {}, onSourceShow = {})
        }
    }
}

private const val PREVIEW_ROWS_WIDTH_DP = 640
