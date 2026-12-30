package app.notekea.editor.presentation.viewmodel

import androidx.compose.foundation.text.input.TextFieldState
import app.notekea.core.presentation.ViewModelHost
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.model.EditorVaultEffect

internal interface EditorHost : ViewModelHost<EditorState, EditorEffect> {
    val buffer: TextFieldState

    fun emitToVault(effect: EditorVaultEffect)
}
