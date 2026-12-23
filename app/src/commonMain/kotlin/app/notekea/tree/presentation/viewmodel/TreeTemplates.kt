package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.Job

/**
 * New notes from a template in the sidebar: the template picker opens for the selected folder, the
 * note is made with its name ready to type and opened, and the template fills it once its name is set ([fill]).
 */
internal class TreeTemplates(
    private val host: TreeHost,
    private val vaultPath: String,
    private val newNotes: NewNoteTools
) {
    private class Unfilled(var note: RelativePath, val template: RelativePath)

    // The notes made from a template whose names are not set yet, each filled from its own once its name is.
    private val unfilled = mutableListOf<Unfilled>()

    /** Reads where the vault keeps its templates, whose notes the tree draws as templates. */
    suspend fun loadSettings() {
        val settings = newNotes.vaultSettings.templatesOrDefault(vaultPath)
        host.reduce { it.copy(templatesFolder = settings.folder) }
    }

    fun choose() {
        host.emit(
            VaultTreeEffect.ChooseTemplate(targetFolder(host.state.value))
        )
    }

    /** Makes a note in the intent's folder with its name ready to type, opens it, and keeps its template for later. */
    fun create(intent: VaultTreeIntent.OnNoteFromTemplate) {
        val onCreated = { path: RelativePath ->
            unfilled += Unfilled(path, intent.template)
            host.open(path)
        }

        host.create(false, onCreated) { newNotes.createNote(vaultPath, intent.folder, intent.baseName) }
    }

    /** The unfilled notes inside [from] are inside [to] now. */
    fun moved(from: RelativePath, to: RelativePath) {
        unfilled.forEach { it.note = it.note.rebased(from, to) }
    }

    fun forget(path: RelativePath) {
        unfilled.removeAll { it.note.isWithin(path) }
    }

    /**
     * Fills [named], its name now set, when it was made from a template, once [links] are updated; a failure shows in
     * the banner.
     */
    fun fill(named: RelativePath, links: Job? = null) {
        val made = unfilled.firstOrNull { it.note == named } ?: return

        host.launch {
            links?.join()
            if (unfilled.remove(made)) apply(made)
        }
    }

    private suspend fun apply(made: Unfilled) {
        val outcome = newNotes.applyTemplate(
            vaultPath,
            made.note,
            made.template
        )

        when (outcome) {
            is Outcome.Failure -> host.reduce { it.copy(actionError = outcome.error) }
            is Outcome.Success -> host.emit(VaultTreeEffect.NotesRewritten(listOf(made.note)))
        }
    }
}
