package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.tree.presentation.model.VaultTreeEffect
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.Job

internal class TreeTemplates(
    private val host: TreeHost,
    private val vaultPath: String,
    private val newNotes: NewNoteTools
) {
    private class Unfilled(var note: RelativePath, val template: RelativePath)

    private val unfilled = mutableListOf<Unfilled>()

    suspend fun loadSettings() {
        val settings = newNotes.vaultSettings.templatesOrDefault(vaultPath)
        host.reduce { it.copy(templatesFolder = settings.folder) }
    }

    fun choose() {
        host.emit(VaultTreeEffect.ChooseTemplate(targetFolder(host.state.value)))
    }

    fun create(intent: VaultTreeIntent.OnNoteFromTemplate) {
        val onCreated = { path: RelativePath ->
            unfilled += Unfilled(path, intent.template)
            host.open(path)
        }

        host.create(false, onCreated) { newNotes.createNote(vaultPath, intent.folder, intent.baseName) }
    }

    fun moved(from: RelativePath, to: RelativePath) {
        unfilled.forEach { it.note = it.note.rebased(from, to) }
    }

    fun forget(path: RelativePath) {
        unfilled.removeAll { it.note.isWithin(path) }
    }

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
