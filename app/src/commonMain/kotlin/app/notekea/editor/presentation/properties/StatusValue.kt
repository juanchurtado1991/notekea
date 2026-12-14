package app.notekea.editor.presentation.properties

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.designsystem.components.NotekeaStatusPill
import app.notekea.core.presentation.designsystem.components.fields.NotekeaPropertyField
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuState
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.resources.Res
import app.notekea.resources.properties_empty
import app.notekea.resources.properties_status_add
import app.notekea.resources.properties_status_new
import org.jetbrains.compose.resources.stringResource

/**
 * The status as a pill in its color (design 2B, 2026-12-14); a click lists the person's [statuses] to pick one and
 * "Add status…", which asks a new one's name in place: it joins the statuses and becomes this one.
 */
@Composable
internal fun StatusValue(
    key: String,
    status: String,
    statuses: List<String>,
    onIntent: (EditorIntent) -> Unit
) {
    var isAdding by remember(key) { mutableStateOf(value = false) }

    fun added(typed: String) {
        isAdding = false

        if (typed.isNotBlank()) {
            onIntent(
                PropertyIntent.OnStatusAdd(key = key, status = typed)
            )
        }
    }

    if (isAdding) {
        NewStatusField(onDone = { added(typed = it) })
        return
    }

    val menuState = remember { NotekeaContextMenuState() }

    val belowRow = with(LocalDensity.current) {
        Offset(
            x = 0f,
            y = NotekeaDimensions.MenuItemHeight.toPx()
        )
    }

    val choices = statuses.map {
        NotekeaMenuItem(
            label = it,
            onClick = {
                onIntent(
                    PropertyIntent.OnValueChange(
                        key = key,
                        value = PropertyValue.Text(text = it)
                    )
                )
            },
            isChecked = it == status
        )
    }

    val add = NotekeaMenuItem(
        label = stringResource(resource = Res.string.properties_status_add),
        onClick = { isAdding = true },
        icon = NotekeaIcons.AddRow
    )

    NotekeaContextMenuArea(
        sections = listOf(choices, listOf(add)),
        state = menuState,
        takesFocus = false
    ) {
        NotekeaStatusPill(
            text = status.ifEmpty { stringResource(resource = Res.string.properties_empty) },
            color = NotekeaColors.statusAt(index = statuses.indexOf(status)),
            modifier = Modifier
                .focusProperties { canFocus = false }
                .clickable(role = Role.DropdownList) { menuState.open(at = belowRow) }
                .pointerHoverIcon(icon = PointerIcon.Hand)
        )
    }
}

/** The name of a new status, focused at once: Enter or leaving it gives what was typed, Esc nothing. */
@Composable
private fun NewStatusField(onDone: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    var wasFocused by remember { mutableStateOf(value = false) }

    NotekeaPropertyField(
        value = "",
        onCommit = onDone,
        modifier = Modifier
            .focusRequester(focusRequester = focus)
            .onFocusChanged {
                // Leaving it empty commits nothing, so it closes here; a name typed is given by onCommit.
                if (wasFocused && !it.isFocused) onDone("")
                wasFocused = it.isFocused
            },
        placeholder = stringResource(resource = Res.string.properties_status_new)
    )

    LaunchedEffect(Unit) { focus.requestFocus() }
}

@Preview
@Composable
private fun StatusValuePreview() {
    NotekeaPreviewThemes {
        StatusValue(
            key = KnownProperty.STATUS.key,
            status = PropertyPreferences.DEFAULT_STATUSES.first(),
            statuses = PropertyPreferences.DEFAULT_STATUSES,
            onIntent = {}
        )
    }
}
