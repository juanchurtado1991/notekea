package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FileOpener
import app.notekea.core.notes.domain.files.FileRevealer

internal class TreeFiles(
    private val host: TreeHost,
    private val vaultPath: String,
    private val fileOpener: FileOpener,
    private val fileRevealer: FileRevealer
) {
    fun openWithApp(path: RelativePath) {
        host.launch {
            val outcome = fileOpener.open(vaultPath, path)

            if (outcome is Outcome.Failure) {
                host.reduce { it.copy(actionError = outcome.error) }
            }
        }
    }

    fun showInFileManager(path: RelativePath) {
        host.launch {
            val outcome = fileRevealer.reveal(vaultPath, path)

            if (outcome is Outcome.Failure) {
                host.reduce { it.copy(actionError = outcome.error) }
            }
        }
    }
}
