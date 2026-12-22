package app.notekea.vault.presentation.welcome

import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.vault.domain.FakeVaultImporter
import app.notekea.vault.domain.Vault
import app.notekea.vault.domain.VaultError
import app.notekea.vault.domain.VaultFixture
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Import a vault from a repository, on the welcome screen. */
@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeImportTest : ViewModelTestBase() {
    private val fixture = VaultFixture()
    private val importer = FakeVaultImporter()

    private fun TestScope.startedViewModel(): WelcomeViewModel = welcomeOver(fixture, importer = importer)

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

    private fun importFormOf(viewModel: WelcomeViewModel): ImportVaultForm? =
        viewModel.state.value.panel as? ImportVaultForm

    @Test
    fun `a new vault started over the import closes it, so Cancel goes back to the start`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(WelcomeIntent.OnImportClick)
        advanceUntilIdle()
        viewModel.onIntent(WelcomeIntent.OnCreateVaultClick("My Notes"))
        advanceUntilIdle()

        viewModel.onIntent(WelcomeIntent.OnNewVaultCancel)

        assertEquals(null, viewModel.state.value.panel)
    }

    @Test
    fun `a repository is brought into a folder named after it, in Documents, and opens as the vault`() =
        runTest(testDispatcher) {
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
                listOf<Any?>(state.openedVault, state.panel, importer.imported, state.isBusy)
            )
        }

    @Test
    fun `the folder follows the address until the person names it`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(WelcomeIntent.OnImportClick)
        advanceUntilIdle()
        viewModel.onIntent(WelcomeIntent.OnImportUrlChange(REPOSITORY))
        val followed = importFormOf(viewModel)?.name
        viewModel.onIntent(WelcomeIntent.OnImportNameChange("Work"))
        viewModel.onIntent(WelcomeIntent.OnImportUrlChange("https://example.com/other.git"))

        assertEquals(
            "notes" to "Work",
            followed to importFormOf(viewModel)?.name
        )
    }

    @Test
    fun `each way an import fails keeps the panel open with its problem, and leaves no folder`() =
        runTest(testDispatcher) {
            val problems = listOf(
                VaultError.RepositoryRefused,
                VaultError.RepositoryOffline,
                VaultError.RepositoryBadAddress,
                VaultError.RepositoryFailed("not a repository")
            )

            val seen = problems.map { problem ->
                val viewModel = startedViewModel()
                importer.failure = problem
                importing(viewModel)
                val state = viewModel.state.value
                listOf(state.error, state.panel != null, state.isBusy, state.openedVault)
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
        runTest(testDispatcher) {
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
                    importer.imported
                )
            )
        }

    @Test
    fun `Cancel stops an import half way, takes its folder away and leaves the panel to try again`() =
        runTest(testDispatcher) {
            val viewModel = startedViewModel()
            importer.gate = CompletableDeferred()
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
                    stopped.panel != null,
                    stopped.openedVault,
                    fixture.fileSystem.discarded,
                    viewModel.state.value.panel
                )
            )
        }

    @Test
    fun `the import's folder can be put elsewhere, and editing a field clears its problem`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        importer.failure = VaultError.RepositoryRefused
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
                importFormOf(viewModel)?.parentPath
            )
        )
    }

    private companion object {
        const val REPOSITORY = "https://github.com/ana/notes.git"
        const val IMPORTED = "/home/ana/Documents/notes"
    }
}
