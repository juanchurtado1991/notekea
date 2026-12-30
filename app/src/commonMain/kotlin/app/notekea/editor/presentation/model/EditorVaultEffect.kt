package app.notekea.editor.presentation.model

import app.notekea.core.notes.domain.RelativePath

sealed interface EditorVaultEffect {
    data class UnsavedKept(val note: RelativePath, val copy: RelativePath?) : EditorVaultEffect

    data class Renamed(val from: RelativePath, val to: RelativePath) : EditorVaultEffect
}
