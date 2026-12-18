package app.notekea.editor.presentation.properties

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.resources.Res
import app.notekea.resources.properties_show_form
import app.notekea.resources.properties_title
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_WIDTH_DP = 640
private const val SOURCE_LINE = "status: draft"

/**
 * The note's properties under its title, as one line of chips (design A, 2026-12-18): each opens to be renamed, edited
 * or removed, then "Add property", whose menu also has Show source. The source swaps the chips for the YAML as written;
 * frontmatter the form cannot read is shown that way, so nothing is lost.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PropertiesView(
    state: EditorState,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val content = state.properties

    // The source stays while it is being typed in, even once its YAML is valid, empty or saved: it never vanishes.
    var isEditingSource by remember(state.notePath) { mutableStateOf(value = false) }

    val isHidden =
        content == FrontmatterContent.None &&
            !state.isSourceShown &&
            !isEditingSource

    if (isHidden) return

    val isInvalid = content is FrontmatterContent.Invalid

    val isSourceVisible =
        isInvalid ||
            state.isSourceShown ||
            isEditingSource

    if (isSourceVisible) {
        Column(modifier = modifier.fillMaxWidth()) {
            SourceHeader(state = state, isEditingSource = isEditingSource, onIntent = onIntent)

            PropertiesSource(
                state = state,
                invalidLine = (content as? FrontmatterContent.Invalid)?.line,
                onEditingChange = { isEditingSource = it },
                onIntent = onIntent
            )
        }

        return
    }

    val properties = (content as? FrontmatterContent.Properties)?.properties.orEmpty()
    val keys = properties.map(NoteProperty::key)

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        // Keyed by name, so an open chip stays with its property when another is added or removed.
        properties.forEach {
            key(it.key) {
                PropertyChip(
                    property = it,
                    keys = keys,
                    statuses = state.statuses,
                    onIntent = onIntent,
                    today = state.today
                )
            }
        }

        AddPropertyRow(
            choices = state.propertyChoices,
            onIntent = onIntent,
            onSourceShow = { onIntent(PropertyIntent.OnSourceToggle) }
        )
    }
}

/**
 * "Properties" over the source, with Show properties at the end; while the source is being typed in, Show properties
 * leaves it (which saves it) and shows the chips. YAML the form cannot read has no way back until it is fixed.
 */
@Composable
private fun SourceHeader(
    state: EditorState,
    isEditingSource: Boolean,
    onIntent: (EditorIntent) -> Unit
) {
    val focusManager = LocalFocusManager.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(resource = Res.string.properties_title),
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        fun toggleSource() {
            if (isEditingSource) focusManager.clearFocus()
            if (state.isSourceShown || !isEditingSource) onIntent(PropertyIntent.OnSourceToggle)
        }

        if (state.properties !is FrontmatterContent.Invalid) {
            SourceToggle(onToggle = { toggleSource() })
        }
    }
}

@Composable
private fun SourceToggle(onToggle: () -> Unit) {
    NotekeaIconButton(
        icon = NotekeaIcons.Properties,
        label = stringResource(resource = Res.string.properties_show_form),
        onClick = onToggle,
        takesFocus = false
    )
}

@Preview
@Composable
private fun PropertiesViewPreview() {
    NotekeaPreviewThemes {
        Box(modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp)) {
            PropertiesView(
                state = EditorState(
                    notePath = EditorPreviewData.path,
                    properties = EditorPreviewData.typedProperties
                ),
                onIntent = {}
            )
        }
    }
}

@Preview
@Composable
private fun PropertiesViewSourcePreview() {
    NotekeaPreviewThemes {
        Box(modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp)) {
            PropertiesView(
                state = EditorState(
                    properties = FrontmatterContent.Invalid(line = 1),
                    propertiesSource = SOURCE_LINE
                ),
                onIntent = {}
            )
        }
    }
}
