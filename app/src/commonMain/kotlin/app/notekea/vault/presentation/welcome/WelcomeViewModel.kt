package app.notekea.vault.presentation.welcome

import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.ViewModelHost
import app.notekea.core.presentation.platform.WindowCloseGuard
import app.notekea.vault.domain.CreateVaultUseCase
import app.notekea.vault.domain.FolderPicker
import app.notekea.vault.domain.GetRecentVaultsUseCase
import app.notekea.vault.domain.ImportVaultUseCase
import app.notekea.vault.domain.LocateVaultUseCase
import app.notekea.vault.domain.OpenVaultUseCase
import app.notekea.vault.domain.RemoveRecentVaultUseCase
import app.notekea.vault.domain.RestoreLastVaultUseCase
import app.notekea.vault.domain.SampleVaultSource
import app.notekea.vault.domain.Vault
import app.notekea.vault.domain.VaultError
import app.notekea.vault.domain.VaultFileSystem
import kotlinx.coroutines.flow.first

/**
 * Welcome flow: restores the last vault at startup unless General says not to, opens, creates and locates vaults and
 * keeps the recent list fresh; it has no one-shot effects.
 */
class WelcomeViewModel(
    platformConventions: PlatformConventions,
    private val createVault: CreateVaultUseCase,
    private val getRecentVaults: GetRecentVaultsUseCase,
    private val locateVault: LocateVaultUseCase,
    private val openVault: OpenVaultUseCase,
    private val folderPicker: FolderPicker,
    private val removeRecentVault: RemoveRecentVaultUseCase,
    private val restoreLastVault: RestoreLastVaultUseCase,
    private val vaultFileSystem: VaultFileSystem,
    private val preferencesStore: AppPreferencesStore,
    private val sampleVault: SampleVaultSource,
    importVault: ImportVaultUseCase
) : BaseViewModel<WelcomeState, WelcomeIntent, Nothing>(
        WelcomeState(platformConventions)
    ) {

    /** What the open vault's screens still hold: nothing takes its place or closes it before [leaving] asked here. */
    val openVaultGuard = WindowCloseGuard()

    private val host = object :
        WelcomeHost,
        ViewModelHost<WelcomeState, Nothing> by hostOf(::showUnexpectedError) {
        override suspend fun open(
            open: suspend () -> Outcome<Vault, VaultError>
        ) = openNow(open)
    }

    private val importing = WelcomeImport(
        host,
        importVault,
        vaultFileSystem,
        folderPicker
    )

    init {
        launchGuarded(::showUnexpectedError) {
            // Settings → General can ask for the welcome screen instead of the last vault at startup.
            val opensLast = preferencesStore.observe().first().opensLastVault

            val restored = if (opensLast) restoreLastVault() else null
            val recentVaults = getRecentVaults()

            reduce {
                it.copy(isLoading = false, openedVault = restored, recentVaults = recentVaults)
            }
        }
    }

    override fun handleIntent(intent: WelcomeIntent) {
        // While a vault opens, a second click (or a key) opens nothing beside it: the buttons only look disabled.
        // While a vault opens nothing else is taken, but the error's dismissal and an import's Cancel.
        val isAllowed = intent is WelcomeIntent.OnErrorDismiss || intent is WelcomeIntent.OnImportCancel

        val isIgnored = state.value.isBusy && !isAllowed
        if (isIgnored) return

        when (intent) {
            is WelcomeIntent.OnCreateVaultClick -> {
                startNewVault(
                    intent.suggestedName
                )
            }

            WelcomeIntent.OnErrorDismiss -> {
                reduce { it.copy(error = null, hasUnexpectedError = false) }
            }

            is WelcomeIntent.Import -> {
                importing.on(intent)
            }

            is WelcomeIntent.OnLocateVaultClick -> {
                locate(intent.missingPath)
            }

            WelcomeIntent.OnNewVaultCancel -> {
                reduce { it.copy(panel = null, error = null) }
            }

            WelcomeIntent.OnNewVaultConfirm -> {
                confirmNewVault()
            }

            WelcomeIntent.OnNewVaultLocationClick -> {
                changeNewVaultLocation()
            }

            is WelcomeIntent.OnNewVaultNameChange -> {
                updateNewVaultForm { it.copy(intent.name) }
            }

            WelcomeIntent.OnOpenFolderClick -> {
                pickAndOpen()
            }

            is WelcomeIntent.OnRecentVaultClick -> {
                openWith { openVault(intent.path) }
            }

            WelcomeIntent.OnSampleVaultClick -> {
                openWith { openSample() }
            }

            is WelcomeIntent.OnRemoveRecentVaultClick -> {
                remove(intent.path)
            }

            WelcomeIntent.OnSwitchVaultClick -> {
                switchVault()
            }
        }
    }

    private fun changeNewVaultLocation() {
        val form = state.value.panel as? NewVaultForm ?: return

        launchGuarded(::showUnexpectedError) {
            val parentPath = folderPicker.pickFolder(form.parentPath) ?: return@launchGuarded

            updateNewVaultForm { it.copy(parentPath = parentPath) }
        }
    }

    private fun confirmNewVault() {
        val form = state.value.panel as? NewVaultForm ?: return
        openWith { createVault(form.parentPath, form.name) }
    }

    private fun locate(missingPath: String) {
        launchGuarded(::showUnexpectedError) {
            val newPath = folderPicker.pickFolder(null) ?: return@launchGuarded
            openNow { locateVault(missingPath, newPath) }
        }
    }

    private suspend fun openNow(open: suspend () -> Outcome<Vault, VaultError>) {
        leaving {
            val outcome = open()
            val recentVaults = getRecentVaults()

            reduce {
                reduceOpenOutcome(state = it, outcome = outcome).copy(recentVaults = recentVaults)
            }
        }
    }

    /**
     * The one way out of the open vault, if there is one: [then] runs once its text is kept, or the person said to lose
     * it. One at a time, as a folder can be picked while another vault opens.
     */
    private suspend fun leaving(then: suspend () -> Unit) {
        if (state.value.isBusy) return
        reduce { it.copy(isBusy = true, error = null, hasUnexpectedError = false) }

        if (openVaultGuard.mayClose()) then() else reduce { it.copy(isBusy = false) }
    }

    private fun openWith(open: suspend () -> Outcome<Vault, VaultError>) {
        launchGuarded(::showUnexpectedError) { openNow(open) }
    }

    // A new folder for the sample vault in Documents, numbered when one is there already, filled and opened.
    private suspend fun openSample(): Outcome<Vault, VaultError> {
        val parent = vaultFileSystem.suggestedParentFolder()

        val folder = sampleFolderIn(parent)
            ?: return Outcome.Failure(VaultError.CreationFailed(parent))

        return when (val copied = sampleVault.copyTo(folder)) {
            is Outcome.Success -> openVault(folder)
            is Outcome.Failure -> copied
        }
    }

    // "Notekea Sample Vault", or "… 2" and on when one is there already with its files.
    private suspend fun sampleFolderIn(parent: String): String? {
        for (number in 1..MAX_SAMPLES) {
            val name = if (number == 1) SAMPLE_NAME else "$SAMPLE_NAME $number"
            val created = vaultFileSystem.createFolder(parent, name)
            if (created is Outcome.Success) return created.value
        }

        return null
    }

    private fun pickAndOpen() {
        launchGuarded(::showUnexpectedError) {
            val path = folderPicker.pickFolder(null) ?: return@launchGuarded
            openNow { openVault(path) }
        }
    }

    private fun remove(path: String) {
        launchGuarded(::showUnexpectedError) {
            removeRecentVault(path)
            val recentVaults = getRecentVaults()
            reduce { it.copy(recentVaults = recentVaults) }
        }
    }

    private fun showUnexpectedError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(isLoading = false, isBusy = false, hasUnexpectedError = true) }
    }

    private fun startNewVault(suggestedName: String) {
        launchGuarded(::showUnexpectedError) {
            val parentPath = vaultFileSystem.suggestedParentFolder()
            val form = NewVaultForm(suggestedName, parentPath)
            reduce { it.copy(panel = form, error = null) }
        }
    }

    private fun switchVault() {
        launchGuarded(::showUnexpectedError) {
            leaving {
                val recentVaults = getRecentVaults()
                reduce { it.copy(isBusy = false, openedVault = null, recentVaults = recentVaults) }
            }
        }
    }

    private fun updateNewVaultForm(transform: (NewVaultForm) -> NewVaultForm) {
        reduce { state ->
            val form = state.panel as? NewVaultForm ?: return@reduce state
            state.copy(panel = transform(form), error = null)
        }
    }

    companion object {
        private const val SAMPLE_NAME = "Notekea Sample Vault"
        private const val MAX_SAMPLES = 20
        private const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error in the welcome flow"
    }
}
