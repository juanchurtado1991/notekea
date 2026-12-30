package app.notekea.feature.editor.presentation.properties

import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import app.notekea.core.designsystem.components.NotekeaStatusPill
import app.notekea.core.designsystem.components.fields.NotekeaPropertyField
import app.notekea.core.designsystem.components.focusBorder
import app.notekea.core.designsystem.components.menus.NotekeaMenuBelow
import app.notekea.core.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.designsystem.theme.NotekeaColors
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.feature.editor.presentation.model.PropertyIntent
import app.notekea.resources.Res
import app.notekea.resources.properties_empty
import app.notekea.resources.properties_status_add
import app.notekea.resources.properties_status_new
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun StatusValue(
    key: String,
    status: String,
    statuses: List<String>,
    onIntent: (PropertyIntent) -> Unit,
    takesFocus: Boolean = true
) {
    var isAdding by remember(key) { mutableStateOf(false) }

    fun added(typed: String) {
        isAdding = false

        if (typed.isNotBlank()) {
            onIntent(PropertyIntent.OnStatusAdd(key, typed))
        }
    }

    if (isAdding) {
        NewStatusField({ added(it) })
        return
    }

    val choices = statuses.map {
        NotekeaMenuItem(
            it,
            {
                onIntent(PropertyIntent.OnValueChange(key, PropertyValue.Text(it)))
            },
            isChecked = it == status
        )
    }

    val add = NotekeaMenuItem(
        stringResource(Res.string.properties_status_add),
        { isAdding = true },
        NotekeaIcons.AddRow
    )

    NotekeaMenuBelow(
        listOf(choices, listOf(add)),
        NotekeaDimensions.MenuItemHeight,
        takesFocus = takesFocus
    ) { open ->
        NotekeaStatusPill(
            status.ifEmpty { stringResource(Res.string.properties_empty) },
            NotekeaColors.statusAt(statuses.indexOf(status)),
            Modifier
                .focusProperties { canFocus = takesFocus }
                .focusBorder(MaterialTheme.colorScheme.primary, CircleShape)
                .clickable(role = Role.DropdownList, onClick = open)
                .pointerHoverIcon(PointerIcon.Hand)
        )
    }
}

@Composable
private fun NewStatusField(onDone: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    var wasFocused by remember { mutableStateOf(false) }

    NotekeaPropertyField(
        "",
        onDone,
        Modifier
            .focusRequester(focusRequester = focus)
            .onFocusChanged {
                // Leaving it empty commits nothing, so it closes here; a typed name comes through onCommit.
                if (wasFocused && !it.isFocused) onDone("")
                wasFocused = it.isFocused
            },
        stringResource(Res.string.properties_status_new)
    )

    LaunchedEffect(Unit) { focus.requestFocus() }
}
