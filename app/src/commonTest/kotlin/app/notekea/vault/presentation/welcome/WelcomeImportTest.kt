package app.notekea.vault.presentation.welcome

import app.notekea.core.domain.Outcome
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.vault.domain.Vault
import app.notekea.vault.domain.VaultError
import app.notekea.vault.domain.VaultFixture
import app.notekea.vault.domain.VaultImporter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Import a vault from a repository, on the welcome screen (the developer's request of 2026-11-14). */
@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeImportTest : ViewModelTestBase() {
    private val fixture = VaultFixture()

    // What bringing a repository answers; a gate holds it open to cancel it half way.
    private var importFailure: VaultError? = null
    private var importGate: CompletableDeferred<Unit>? = null
    private val imported = mutableListOf<List<String?>>()

    private val importer = object : VaultImporter {
        override fun isAddress(remoteUrl: String): Boolean = remoteUrl.startsWith("https://")

        override suspend fun import(
            vaultPath: String,
            remoteUrl: String,
            token: String?
        ): Outcome<Unit, VaultError> {
            imported += listOf(vaultPath, remoteUrl, token)
            importGate?.await()

            return importFailure?.let {
                Outcome.Failure(it)
            } ?: Outcome.Success(Unit)
        }
    }

    private fun runWelcomeTest(block: suspend TestScope.() -> Unit) = runTest(
        testDispatcher
    ) { block() }

    private fun TestScope.startedViewModel(): WelcomeViewModel {
        val viewModel = WelcomeViewModel(
            WelcomePreviewData.platformConventions,
            fixture.createVault,
            fixture.getRecentVaults,
            fixture.locateVault,
            fixture.openVault,
            fixture.folderPicker,
            fixture.removeRecentVault,
            fixture.restoreLastVault,
            fixture.fileSystem,
            FakeAppPreferencesStore(AppPreferences()),
            { Outcome.Success(Unit) },
            fixture.importVault(importer)
        )

        advanceUntilIdle()

        return viewModel
    }

    private fun TestScope.importing(
        viewModel: WelcomeViewModel,
        url: String = REPOSITORY,
        token: String = ""
    ) {
        viewModel.onIntent(WelcomeIntent.OnImportClick)
        advanceUntilIdle()
        viewModel.onIntent(WelcomeIntent.OnImportUrlChange(url))
        viewModel.onIntent(WelcomeIntent.OnImportTokenChange(token))
        viewModel.onIntent(WelcomeIntent.OnImportConfirm)
        advanceUntilIdle()
    }

    @Test
    fun `a repository is brought into a folder named after it, in Documents, and opens as the vault`() =
        runWelcomeTest {
            val viewModel = startedViewModel()

            importing(viewModel, token = "secret")

            val state = viewModel.state.value

            assertEquals(
                listOf<Any?>(
                    Vault.fromPath(IMPORTED),
                    null,
                    listOf(listOf(IMPORTED, REPOSITORY, "secret")),
                    false
                ),
                listOf<Any?>(state.openedVault, state.importForm, imported, state.isBusy)
            )
        }

    @Test
    fun `the folder follows the address until the person names it`() = runWelcomeTest {
        val viewModel = startedViewModel()
        viewModel.onIntent(WelcomeIntent.OnImportClick)
        advanceUntilIdle()
        viewModel.onIntent(WelcomeIntent.OnImportUrlChange(REPOSITORY))
        val followed = viewModel.state.value.importForm
            ?.name
        viewModel.onIntent(WelcomeIntent.OnImportNameChange("Work"))
        viewModel.onIntent(WelcomeIntent.OnImportUrlChange("https://example.com/other.git"))

        assertEquals(
            "notes" to "Work",
            followed to viewModel.state.value.importForm
                ?.name
        )
    }

    @Test
    fun `each way an import fails keeps the panel open with its problem, and leaves no folder`() = runWelcomeTest {
        val problems = listOf(
            VaultError.RepositoryRefused,
            VaultError.RepositoryOffline,
            VaultError.RepositoryBadAddress,
            VaultError.RepositoryFailed("not a repository")
        )

        val seen = problems.map { problem ->
            val viewModel = startedViewModel()
            importFailure = problem
            importing(viewModel)
            val state = viewModel.state.value
            listOf(state.error, state.importForm != null, state.isBusy, state.openedVault)
        }

        assertEquals(
            problems.map {
                listOf(it, true, false, null)
            } to List(4) { IMPORTED },
            seen to fixture.fileSystem.discarded
        )
    }

    @Test
    fun `no address, a name no folder can have and a folder that holds files are said without asking Git`() =
        runWelcomeTest {
            fixture.fileSystem.filled += IMPORTED

            val noAddress = startedViewModel().also { importing(it, "  ") }

            val taken = startedViewModel().also { importing(it) }

            val badName = startedViewModel().also {
                it.onIntent(WelcomeIntent.OnImportClick)
                advanceUntilIdle()
                it.onIntent(WelcomeIntent.OnImportUrlChange(REPOSITORY))
                it.onIntent(WelcomeIntent.OnImportNameChange("a/b"))
                it.onIntent(WelcomeIntent.OnImportConfirm)
                advanceUntilIdle()
            }

            assertEquals(
                listOf<Any?>(
                    VaultError.RepositoryBadAddress,
                    VaultError.FolderAlreadyExists(IMPORTED),
                    VaultError.InvalidName,
                    emptyList<Any>()
                ),
                listOf<Any?>(
                    noAddress.state.value.error,
                    taken.state.value.error,
                    badName.state.value.error,
                    imported
                )
            )
        }

    @Test
    fun `Cancel stops an import half way, takes its folder away and leaves the panel to try again`() = runWelcomeTest {
        val viewModel = startedViewModel()
        importGate = CompletableDeferred()
        importing(viewModel)
        val busy = viewModel.state.value.isBusy

        viewModel.onIntent(WelcomeIntent.OnImportCancel)
        advanceUntilIdle()
        val stopped = viewModel.state.value

        viewModel.onIntent(WelcomeIntent.OnImportCancel)
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(true, false, true, null, listOf(IMPORTED), null),
            listOf<Any?>(
                busy,
                stopped.isBusy,
                stopped.importForm != null,
                stopped.openedVault,
                fixture.fileSystem.discarded,
                viewModel.state.value.importForm
            )
        )
    }

    @Test
    fun `the import's folder can be put elsewhere, and editing a field clears its problem`() = runWelcomeTest {
        val viewModel = startedViewModel()
        importFailure = VaultError.RepositoryRefused
        importing(viewModel)
        val failed = viewModel.state.value.error

        fixture.folderPicker.nextPick = "/home/ana/Work"
        viewModel.onIntent(WelcomeIntent.OnImportLocationClick)
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(VaultError.RepositoryRefused, null, "/home/ana/Work"),
            listOf<Any?>(
                failed,
                viewModel.state.value.error,
                viewModel.state.value.importForm
                    ?.parentPath
            )
        )
    }

    /** For the welcome screen's other tests, which import nothing. */
    object NoImporter : VaultImporter {
        override fun isAddress(remoteUrl: String): Boolean = false

        override suspend fun import(
            vaultPath: String,
            remoteUrl: String,
            token: String?
        ): Outcome<Unit, VaultError> = Outcome.Failure(VaultError.RepositoryBadAddress)
    }

    private companion object {
        const val REPOSITORY = "https://github.com/ana/notes.git"
        const val IMPORTED = "/home/ana/Documents/notes"
    }
}
