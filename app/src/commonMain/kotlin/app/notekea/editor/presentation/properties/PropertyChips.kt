package app.notekea.editor.presentation.properties

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.components.focusBorder
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopover
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.readableDate
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.resources.Res
import app.notekea.resources.properties_empty
import org.jetbrains.compose.resources.stringResource

private const val VALUE_MAX_WIDTH_DP = 240
private const val ITEMS_SEPARATOR = ", "
private const val TAG_MARK = "#"
private const val SOURCE_KEY_SEPARATOR = ":"

/**
 * One property as a chip on the line under the title: its type's icon, name and value. A click
 * opens its row in a popover, where it is renamed, edited or removed; a status keeps its pill, which picks another,
 * and a checkbox is ticked on the chip itself.
 */
@Composable
internal fun PropertyChip(
    property: NoteProperty,
    keys: List<String>,
    statuses: List<String>,
    onIntent: (EditorIntent) -> Unit,
    today: CalendarDate?
) {
    var isOpen by remember { mutableStateOf(false) }

    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small

    val status = (property.value as? PropertyValue.Text)?.text?.takeIf {
        KnownProperty.isStatus(property.key)
    }

    Box {
        Row(
            Modifier
                .heightIn(min = NotekeaDimensions.CompactControlSize)
                .focusBorder(color = colors.primary, shape = shape)
                .clip(shape = shape)
                .border(
                    width = NotekeaDimensions.BorderWidth,
                    color = colors.outlineVariant,
                    shape = shape
                ).clickable(role = Role.Button) { isOpen = true }
                .pointerHoverIcon(icon = PointerIcon.Hand)
                .padding(horizontal = NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            Icon(
                PropertyIcons.of(property),
                null,
                Modifier.size(NotekeaDimensions.BadgeIconSize),
                colors.onSurfaceVariant
            )

            Text(
                property.key,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )

            ChipValue(
                property,
                status = status,
                statuses = statuses,
                onIntent = onIntent
            )
        }

        if (isOpen) {
            NotekeaPopover({ isOpen = false }) {
                PopoverKeys({ isOpen = false }) {
                    PropertyRow(
                        property,
                        keys,
                        statuses,
                        onIntent,
                        today,
                        POPOVER_KEY_WIDTH_DP.dp,
                        true
                    )
                }
            }
        }
    }
}

/**
 * Keeps the keyboard in the popover while it is open: a field left with Enter or Esc gives the focus back to it, so the
 * next Esc closes it ([onClose]) instead of reaching the note behind.
 */
@Composable
private fun PopoverKeys(onClose: () -> Unit, content: @Composable () -> Unit) {
    val focus = remember { FocusRequester() }

    Box(
        Modifier
            .focusRequester(focusRequester = focus)
            .onFocusChanged {
                if (!it.hasFocus) focus.requestFocus()
            }.focusable()
            .onKeyEvent {
                val isEscape = it.type == KeyEventType.KeyDown && it.key == Key.Escape
                if (isEscape) onClose()
                isEscape
            }
    ) { content() }

    LaunchedEffect(focus) { focus.requestFocus() }
}

/** The value as the chip shows it: the status's pill, a checkbox, or the value as text. */
@Composable
private fun ChipValue(
    property: NoteProperty,
    statuses: List<String>,
    onIntent: (EditorIntent) -> Unit,
    status: String?
) {
    val value = property.value

    when {
        status != null -> {
            StatusValue(
                property.key,
                status,
                statuses,
                onIntent
            )
        }

        value is PropertyValue.Checkbox -> {
            NotekeaCheckbox(
                value.isChecked,
                {
                    onIntent(
                        PropertyIntent.OnValueChange(
                            property.key,
                            PropertyValue.Checkbox(!value.isChecked)
                        )
                    )
                },
                property.key
            )
        }

        else -> {
            val text = summaryOf(property)

            val color = if (text.isEmpty()) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            }

            Text(
                text.ifEmpty { stringResource(Res.string.properties_empty) },
                Modifier.widthIn(max = VALUE_MAX_WIDTH_DP.dp),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** A value as one short line: a date as it is read, a list's items (tags with their `#`), the rest as written. */
@Composable
private fun summaryOf(property: NoteProperty): String = when (val value = property.value) {
    is PropertyValue.Text -> {
        value.text
    }

    is PropertyValue.Number -> {
        value.text
    }

    is PropertyValue.Date -> {
        readableDate(value.date)
    }

    is PropertyValue.Checkbox -> {
        value.isChecked.toString()
    }

    is PropertyValue.Other -> {
        value.source.substringAfter(SOURCE_KEY_SEPARATOR).trim()
    }

    is PropertyValue.Items -> {
        val isTags = PropertyKeys.isTags(property.key)

        value.items.joinToString(ITEMS_SEPARATOR) {
            if (isTags) TAG_MARK + it else it
        }
    }
}

private const val POPOVER_KEY_WIDTH_DP = 120

@Preview
@Composable
private fun PropertyChipPreview() {
    NotekeaPreviewThemes {
        Row(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
            EditorPreviewData
                .typedProperties
                .properties
                .take(n = 3)
                .forEach {
                    PropertyChip(
                        it,
                        emptyList(),
                        emptyList(),
                        {},
                        null
                    )
                }
        }
    }
}
