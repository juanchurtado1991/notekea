package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.foundation.text.input.TextFieldState
import app.notekea.core.ui.mvi.ViewModelHost
import app.notekea.feature.editor.presentation.model.EditorEffect
import app.notekea.feature.editor.presentation.model.EditorState
import app.notekea.feature.editor.presentation.model.EditorVaultEffect

internal interface EditorHost : ViewModelHost<EditorState, EditorEffect> {
    val buffer: TextFieldState

    fun emitToVault(effect: EditorVaultEffect)
}
