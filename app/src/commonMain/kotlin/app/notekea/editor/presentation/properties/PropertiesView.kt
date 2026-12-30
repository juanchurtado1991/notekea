package app.notekea.editor.presentation.properties

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.resources.Res
import app.notekea.resources.properties_show_form
import app.notekea.resources.properties_title
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PropertiesView(
    state: EditorState,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val content = state.properties

    // The source view never vanishes while being typed in, even once its YAML is valid, empty or saved.
    var isEditingSource by remember(state.notePath) { mutableStateOf(false) }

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
        Column(modifier.fillMaxWidth()) {
            SourceHeader(state, isEditingSource, onIntent)

            PropertiesSource(
                state,
                invalidLine = (content as? FrontmatterContent.Invalid)?.line,
                onEditingChange = { isEditingSource = it },
                onIntent = onIntent
            )
        }

        return
    }

    val properties = (content as? FrontmatterContent.Properties)?.properties.orEmpty()
    val keys = properties.map(NoteProperty::key)

    fun edit(edit: PropertyIntent) = onIntent(PropertyIntent.OnFormEdit(state.visit, edit))

    FlowRow(
        modifier.fillMaxWidth(),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        properties.forEach {
            key(it.key) {
                PropertyChip(
                    it,
                    keys,
                    state.propertyPreferences.statuses,
                    ::edit,
                    state.today
                )
            }
        }

        AddPropertyRow(
            state.propertyChoices,
            ::edit,
            { onIntent(PropertyIntent.OnSourceToggle) }
        )
    }
}

@Composable
private fun SourceHeader(
    state: EditorState,
    isEditingSource: Boolean,
    onIntent: (EditorIntent) -> Unit
) {
    val focusManager = LocalFocusManager.current

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.properties_title),
            Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        fun toggleSource() {
            if (isEditingSource) focusManager.clearFocus()
            if (state.isSourceShown || !isEditingSource) onIntent(PropertyIntent.OnSourceToggle)
        }

        if (state.properties !is FrontmatterContent.Invalid) {
            SourceToggle({ toggleSource() })
        }
    }
}

@Composable
private fun SourceToggle(onToggle: () -> Unit) {
    NotekeaIconButton(
        NotekeaIcons.Properties,
        stringResource(Res.string.properties_show_form),
        onToggle,
        takesFocus = false
    )
}
