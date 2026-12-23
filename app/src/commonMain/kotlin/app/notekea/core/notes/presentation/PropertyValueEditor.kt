package app.notekea.core.notes.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.presentation.designsystem.components.NotekeaChip
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.components.fields.NotekeaDateField
import app.notekea.core.presentation.designsystem.components.fields.NotekeaPropertyField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.readableDate
import app.notekea.resources.Res
import app.notekea.resources.properties_add_item
import app.notekea.resources.properties_calendar
import app.notekea.resources.properties_empty
import app.notekea.resources.properties_other
import app.notekea.resources.properties_remove_item
import org.jetbrains.compose.resources.stringResource

private const val ITEM_FIELD_WIDTH_DP = 120
private const val OTHER_MAX_LINES = 2
private const val PREVIEW_WIDTH_DP = 420
private const val TAG_MARK = "#"
private val NUMBER = Regex("-?\\d+(\\.\\d+)?")

/**
 * Edits a property's value in place by its type; a value the form cannot edit shows as written. Each change goes to
 * [change] at once.
 */
@Composable
fun PropertyValueEditor(
    property: NoteProperty,
    change: (PropertyValue) -> Unit,
    today: CalendarDate?,
    itemFieldWidth: Dp = ITEM_FIELD_WIDTH_DP.dp
) {
    when (val value = property.value) {
        is PropertyValue.Text -> {
            NotekeaPropertyField(
                value.text,
                { change(PropertyValue.Text(it)) },
                placeholder = stringResource(Res.string.properties_empty)
            )
        }

        is PropertyValue.Number -> {
            NotekeaPropertyField(
                value.text,
                { change(PropertyValue.Number(it)) },
                isValid = { NUMBER.matches(it) }
            )
        }

        is PropertyValue.Checkbox -> {
            NotekeaCheckbox(
                value.isChecked,
                { change(PropertyValue.Checkbox(!value.isChecked)) },
                property.key,
                Modifier.padding(start = NotekeaDimensions.SpacingXs)
            )
        }

        is PropertyValue.Date -> {
            DateEditor(value, today, change)
        }

        is PropertyValue.Items -> {
            ItemsEditor(property, value.items, itemFieldWidth, change)
        }

        is PropertyValue.Other -> {
            OtherValue(value.source)
        }
    }
}

@Composable
private fun DateEditor(
    value: PropertyValue.Date,
    today: CalendarDate?,
    change: (PropertyValue) -> Unit
) {
    NotekeaDateField(
        value.date,
        value.date.iso,
        { text -> CalendarDate.ofExactIso(text)?.let { change(PropertyValue.Date(it)) } },
        { change(PropertyValue.Date(it)) },
        stringResource(Res.string.properties_calendar),
        displayText = readableDate(value.date),
        today = today,
        isValid = {
            CalendarDate.ofExactIso(it) != null
        }
    )
}

/** Chips, each with its ✕, and a field that adds what is typed (tags without their `#`). */
@Composable
private fun ItemsEditor(
    property: NoteProperty,
    items: List<String>,
    fieldWidth: Dp,
    change: (PropertyValue) -> Unit
) {
    val isTags = PropertyKeys.isTags(property.key)
    val removeLabel = stringResource(Res.string.properties_remove_item)

    // A field half written adds its item as it goes, after the change that took it away.
    val current by rememberUpdatedState(items)

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs),
        verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            NotekeaChip(
                if (isTags) TAG_MARK + item else item,
                onRemove = { change(PropertyValue.Items(current - item)) },
                removeLabel = removeLabel,
                containerColor = MaterialTheme.colorScheme.surface
            )
        }

        fun addItem(text: String) {
            val item = (if (isTags) MarkdownSyntax.tagNameOf(text) else text).trim()

            if (item.isNotEmpty() && item !in current) {
                change(PropertyValue.Items(current + item))
            }
        }

        // A new field after each change, so what was typed does not stay once it is added.
        key(items) {
            Box(Modifier.width(fieldWidth)) {
                NotekeaPropertyField(
                    "",
                    { addItem(it) },
                    placeholder = stringResource(Res.string.properties_add_item)
                )
            }
        }
    }
}

@Composable
private fun OtherValue(source: String) {
    NotekeaMutedText(
        source
            .substringAfter(delimiter = SOURCE_KEY_SEPARATOR)
            .trim()
            .ifEmpty { stringResource(Res.string.properties_other) },
        Modifier.padding(start = NotekeaDimensions.SpacingXs),
        style = MaterialTheme.typography.bodyMedium,
        maxLines = OTHER_MAX_LINES
    )
}

private const val SOURCE_KEY_SEPARATOR = ":"
private const val PREVIEW_KEY = "tags"
private val PREVIEW_ITEMS = listOf("recipe", "breakfast")

@Preview
@Composable
private fun PropertyValueEditorPreview() {
    NotekeaPreviewThemes {
        Box(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            PropertyValueEditor(
                NoteProperty(
                    PREVIEW_KEY,
                    PropertyValue.Items(PREVIEW_ITEMS)
                ),
                {},
                null
            )
        }
    }
}
