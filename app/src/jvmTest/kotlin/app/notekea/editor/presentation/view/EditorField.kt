package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.text.TextLayoutResult
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState

/** Shows the editor over [buffer]; what it asks for goes to [onIntent]. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.showEditor(
    buffer: TextFieldState,
    state: EditorState = EditorState(RelativePath("Recipes/Arepas.md")),
    onIntent: (EditorIntent) -> Unit = {}
) = setContent {
    NotekeaTheme(false) {
        EditorContent(state, buffer, PreviewPlatformConventions.linux, onIntent)
    }
}

/** The body's field: the note's title is the first text field of the editor. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.field(): SemanticsNodeInteraction = onAllNodes(hasSetTextAction())[1]

/** The text the field lays out: its semantics' text is the note's, not what is shown of it. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.fieldText(): String? {
    val layouts = mutableListOf<TextLayoutResult>()

    field()
        .fetchSemanticsNode()
        .config
        .getOrNull(SemanticsActions.GetTextLayoutResult)
        ?.action
        ?.invoke(layouts)

    return layouts
        .firstOrNull()
        ?.layoutInput
        ?.text
        ?.text
}
