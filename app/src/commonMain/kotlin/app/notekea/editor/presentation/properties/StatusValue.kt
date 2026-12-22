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
 * The status as a pill in its color; a click lists the person's [statuses] to pick one and
 * "Add status…", which asks a new one's name in place: it joins the statuses and becomes this one.
 */
@Composable
internal fun StatusValue(
    key: String,
    status: String,
    statuses: List<String>,
    onIntent: (EditorIntent) -> Unit
) {
    var isAdding by remember(key) { mutableStateOf(false) }

    fun added(typed: String) {
        isAdding = false

        if (typed.isNotBlank()) {
            onIntent(
                PropertyIntent.OnStatusAdd(key, typed)
            )
        }
    }

    if (isAdding) {
        NewStatusField({ added(it) })
        return
    }

    val menuState = remember { NotekeaContextMenuState() }

    val belowRow = with(LocalDensity.current) {
        Offset(
            0f,
            NotekeaDimensions.MenuItemHeight.toPx()
        )
    }

    val choices = statuses.map {
        NotekeaMenuItem(
            it,
            {
                onIntent(
                    PropertyIntent.OnValueChange(
                        key,
                        PropertyValue.Text(it)
                    )
                )
            },
            isChecked = it == status
        )
    }

    val add = NotekeaMenuItem(
        stringResource(Res.string.properties_status_add),
        { isAdding = true },
        NotekeaIcons.AddRow
    )

    NotekeaContextMenuArea(
        listOf(choices, listOf(add)),
        state = menuState,
        takesFocus = false
    ) {
        NotekeaStatusPill(
            status.ifEmpty { stringResource(Res.string.properties_empty) },
            NotekeaColors.statusAt(statuses.indexOf(status)),
            Modifier
                .focusProperties { canFocus = false }
                .clickable(role = Role.DropdownList) { menuState.open(belowRow) }
                .pointerHoverIcon(PointerIcon.Hand)
        )
    }
}

/** The name of a new status, focused at once: Enter or leaving it gives what was typed, Esc nothing. */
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
                // Leaving it empty commits nothing, so it closes here; a name typed is given by onCommit.
                if (wasFocused && !it.isFocused) onDone("")
                wasFocused = it.isFocused
            },
        stringResource(Res.string.properties_status_new)
    )

    LaunchedEffect(Unit) { focus.requestFocus() }
}

@Preview
@Composable
private fun StatusValuePreview() {
    NotekeaPreviewThemes {
        StatusValue(
            KnownProperty.STATUS.key,
            PropertyPreferences.DEFAULT_STATUSES.first(),
            PropertyPreferences.DEFAULT_STATUSES,
            {}
        )
    }
}
