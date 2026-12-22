package app.notekea.editor.presentation.model

import app.notekea.core.notes.domain.RelativePath

/** What the editor did to the vault's files, followed by the window whatever its panes show. */
sealed interface EditorVaultEffect {
    /** What could not be saved of [note] is in [copy], or comes back when the note opens if even that failed (null). */
    data class UnsavedKept(
        val note: RelativePath,
        val copy: RelativePath?
    ) : EditorVaultEffect

    /** The title renamed the note from [from] to [to]: the window updates the links to it. */
    data class Renamed(
        val from: RelativePath,
        val to: RelativePath
    ) : EditorVaultEffect
}
