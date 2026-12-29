package app.notekea.editor.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorVaultEffect

/**
 * Renames the note from its title. It saves first ([saveNow]) so the moved file holds every edit; the tree then updates
 * the links to it, as after its own renames.
 */
internal class EditorRenaming(
    private val host: EditorHost,
    private val vaultPath: String,
    private val renameEntry: RenameEntryUseCase,
    private val disk: EditorDisk,
    private val unsaved: EditorUnsaved,
    private val saveNow: suspend () -> Unit
) {
    suspend fun rename(intent: EditorIntent.OnTitleCommit) {
        val state = host.state.value
        val from = state.notePath?.takeIf { intent.visit == state.visit } ?: return
        val name = intent.name
        if (name.trim() == from.nameWithoutExtension) return
        saveNow()

        when (val outcome = renameEntry(vaultPath, from, name)) {
            is Outcome.Failure -> {
                host.reduce { it.copy(titleError = outcome.error) }
            }

            is Outcome.Success -> {
                host.reduce { it.copy(titleError = null) }
                unsaved.follow(from, outcome.value)
                disk.moveTo(outcome.value)
                host.emitToVault(EditorVaultEffect.Renamed(from, outcome.value))
            }
        }
    }
}
