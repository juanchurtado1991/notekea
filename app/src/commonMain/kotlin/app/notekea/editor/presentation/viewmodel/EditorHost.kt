package app.notekea.editor.presentation.viewmodel

import androidx.compose.foundation.text.input.TextFieldState
import app.notekea.core.presentation.ViewModelHost
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorState

/**
 * What the editor's parts share with [EditorViewModel], which routes the intents to them: the [ViewModelHost] and the
 * text [buffer].
 */
internal interface EditorHost : ViewModelHost<EditorState, EditorEffect> {
    val buffer: TextFieldState
}
