package app.notekea.feature.vault.presentation.welcome

import app.notekea.feature.vault.domain.FolderPicker
import app.notekea.feature.vault.domain.ImportVaultUseCase
import app.notekea.feature.vault.domain.VaultFileSystem
import kotlinx.coroutines.Job

internal class WelcomeImport(
    private val host: WelcomeHost,
    private val importVault: ImportVaultUseCase,
    private val vaultFileSystem: VaultFileSystem,
    private val folderPicker: FolderPicker
) {
    private var job: Job? = null

    fun on(intent: WelcomeIntent.Import) {
        when (intent) {
            WelcomeIntent.OnImportClick -> {
                start()
            }

            WelcomeIntent.OnImportCancel -> {
                cancel()
            }

            WelcomeIntent.OnImportConfirm -> {
                confirm()
            }

            WelcomeIntent.OnImportLocationClick -> {
                changeLocation()
            }

            is WelcomeIntent.OnImportNameChange -> {
                update { it.copy(name = intent.name, isNamed = true) }
            }

            is WelcomeIntent.OnImportTokenChange -> {
                update { it.copy(token = intent.token) }
            }

            is WelcomeIntent.OnImportUrlChange -> {
                update { form ->
                    val followed = ImportVaultUseCase.nameOf(intent.url)
                    val name = if (form.isNamed) form.name else followed
                    form.copy(intent.url, name = name)
                }
            }
        }
    }

    private fun start() {
        host.launch {
            val parentPath = vaultFileSystem.suggestedParentFolder()

            host.reduce {
                it.copy(
                    panel = ImportVaultForm(
                        "",
                        "",
                        "",
                        parentPath
                    ),
                    error = null
                )
            }
        }
    }

    // The screen stays busy until the import really ends: Git's work is not interrupted at once.
    private fun cancel() {
        val running = job?.takeIf { it.isActive }

        if (running != null) {
            running.cancel()

            host.launch {
                running.join()
                host.reduce { it.copy(isBusy = false) }
            }
        } else {
            host.reduce { it.copy(panel = null, error = null) }
        }
    }

    private fun confirm() {
        val form = host.state.value.panel as? ImportVaultForm ?: return
        if (job?.isActive == true) return

        job = host.launch {
            host.open {
                importVault(
                    form.parentPath,
                    form.name,
                    form.url,
                    form.token
                )
            }
        }
    }

    private fun changeLocation() {
        val form = host.state.value.panel as? ImportVaultForm ?: return

        host.launch {
            val parentPath = folderPicker.pickFolder(form.parentPath) ?: return@launch
            update { it.copy(parentPath = parentPath) }
        }
    }

    private fun update(transform: (ImportVaultForm) -> ImportVaultForm) {
        host.reduce { state ->
            val form = state.panel as? ImportVaultForm ?: return@reduce state
            state.copy(panel = transform(form), error = null)
        }
    }
}
