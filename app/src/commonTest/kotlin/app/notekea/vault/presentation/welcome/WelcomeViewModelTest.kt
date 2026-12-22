package app.notekea.vault.presentation.welcome

import app.notekea.core.domain.Outcome
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.vault.domain.FakeVaultFileSystem
import app.notekea.vault.domain.FolderAccess
import app.notekea.vault.domain.Vault
import app.notekea.vault.domain.VaultError
import app.notekea.vault.domain.VaultFixture
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest : ViewModelTestBase() {
    private val fixture = VaultFixture()

    @Test
    fun `startup reopens the last vault`() = runWelcomeTest {
        fixture.addFolder(VaultFixture.NOTES)
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.NOTES))

        val state = startedViewModel().state.value

        assertEquals(false, state.isLoading)

        assertEquals(
            Vault.fromPath(VaultFixture.NOTES),
            state.openedVault
        )
    }

    // Settings → General (5.2, 2026-11-11): the welcome screen instead of the last vault, with it still listed.
    @Test
    fun `startup shows the welcome screen when General says not to reopen the last vault`() = runWelcomeTest {
        fixture.addFolder(VaultFixture.NOTES)
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.NOTES))

        val state = startedViewModel(AppPreferences(opensLastVault = false)).state.value

        assertEquals(
            listOf<Any?>(null, 1),
            listOf(state.openedVault, state.recentVaults.size)
        )
    }

    // 5.1 (2026-11-11): the sample vault is copied into Documents and opened, a second one numbered.
    @Test
    fun `the sample vault opens from a fresh copy in Documents, a second one numbered`() = runWelcomeTest {
        val viewModel = startedViewModel()

        send(viewModel, WelcomeIntent.OnSampleVaultClick)

        val first = viewModel.state.value.openedVault
            ?.path

        send(viewModel, WelcomeIntent.OnSampleVaultClick)

        assertEquals(
            listOf(
                "/home/ana/Documents/Notekea Sample Vault",
                "/home/ana/Documents/Notekea Sample Vault 2"
            ),
            listOf(
                first,
                viewModel.state.value.openedVault
                    ?.path
            )
        )
    }

    @Test
    fun `without recents the welcome screen shows only its actions`() = runWelcomeTest {
        val state = startedViewModel().state.value

        assertEquals(
            WelcomeState(
                WelcomePreviewData.platformConventions,
                false
            ),
            state
        )
    }

    @Test
    fun `a missing last vault stays in the list instead of showing an error`() = runWelcomeTest {
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.ARCHIVE))

        val state = startedViewModel().state.value

        assertNull(state.openedVault)
        assertNull(state.error)

        assertTrue(
            state.recentVaults.single().isMissing
        )
    }

    @Test
    fun `a picked folder opens and joins the recent list`() = runWelcomeTest {
        fixture.addFolder(VaultFixture.WORK)
        fixture.folderPicker.nextPick = VaultFixture.WORK
        val viewModel = startedViewModel()

        send(viewModel, WelcomeIntent.OnOpenFolderClick)

        assertEquals(
            VaultFixture.WORK,
            viewModel.state.value.openedVault
                ?.path
        )

        assertEquals(
            listOf(VaultFixture.WORK),
            viewModel.state.value.recentVaults
                .map { it.vault.path }
        )
    }

    @Test
    fun `cancelling the picker changes nothing`() = runWelcomeTest {
        val viewModel = startedViewModel()
        val before = viewModel.state.value
        send(viewModel, WelcomeIntent.OnOpenFolderClick)
        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun `a permission error is shown until dismissed`() = runWelcomeTest {
        fixture.addFolder(VaultFixture.NOTES, FolderAccess.NOT_READABLE)

        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.WORK))
        fixture.addFolder(VaultFixture.WORK)
        val viewModel = startedViewModel()

        send(viewModel, WelcomeIntent.OnSwitchVaultClick)

        send(
            viewModel,
            WelcomeIntent.OnRecentVaultClick(VaultFixture.NOTES)
        )

        val failed = viewModel.state.value

        send(viewModel, WelcomeIntent.OnErrorDismiss)

        assertEquals(
            VaultError.PermissionDenied(VaultFixture.NOTES),
            failed.error
        )

        assertEquals(false, failed.isBusy)

        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `creating a vault suggests a name and location, then opens it`() = runWelcomeTest {
        val viewModel = startedViewModel()

        send(
            viewModel,
            WelcomeIntent.OnCreateVaultClick(SUGGESTED_NAME)
        )

        val suggested = viewModel.state.value.newVaultForm

        send(
            viewModel,
            WelcomeIntent.OnNewVaultNameChange(NAME)
        )

        send(viewModel, WelcomeIntent.OnNewVaultConfirm)

        assertEquals(
            NewVaultForm(
                SUGGESTED_NAME,
                FakeVaultFileSystem.DEFAULT_PARENT
            ),
            suggested
        )

        assertEquals(
            FakeVaultFileSystem.DEFAULT_PARENT + FakeVaultFileSystem.SEPARATOR + NAME,
            viewModel.state.value.openedVault
                ?.path
        )

        assertNull(viewModel.state.value.newVaultForm)
    }

    @Test
    fun `the new vault location can be changed with the picker`() = runWelcomeTest {
        fixture.folderPicker.nextPick = VaultFixture.WORK
        val viewModel = startedViewModel()

        send(
            viewModel,
            WelcomeIntent.OnCreateVaultClick(SUGGESTED_NAME)
        )

        send(viewModel, WelcomeIntent.OnNewVaultLocationClick)

        assertEquals(
            VaultFixture.WORK,
            viewModel.state.value.newVaultForm
                ?.parentPath
        )

        assertEquals(
            listOf<String?>(FakeVaultFileSystem.DEFAULT_PARENT),
            fixture.folderPicker.initialPaths
        )
    }

    @Test
    fun `an invalid name keeps the form open with an error, and cancel closes it`() = runWelcomeTest {
        val viewModel = startedViewModel()

        send(
            viewModel,
            WelcomeIntent.OnCreateVaultClick(INVALID_NAME)
        )

        send(viewModel, WelcomeIntent.OnNewVaultConfirm)

        val failed = viewModel.state.value

        send(viewModel, WelcomeIntent.OnNewVaultCancel)

        assertEquals(VaultError.InvalidName, failed.error)

        assertEquals(INVALID_NAME, failed.newVaultForm?.name)

        assertNull(viewModel.state.value.newVaultForm)
    }

    @Test
    fun `editing the name clears its error`() = runWelcomeTest {
        val viewModel = startedViewModel()

        send(
            viewModel,
            WelcomeIntent.OnCreateVaultClick(INVALID_NAME)
        )

        send(viewModel, WelcomeIntent.OnNewVaultConfirm)

        send(
            viewModel,
            WelcomeIntent.OnNewVaultNameChange(NAME)
        )

        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `form intents without an open form are ignored`() = runWelcomeTest {
        val viewModel = startedViewModel()
        val before = viewModel.state.value

        listOf(
            WelcomeIntent.OnNewVaultConfirm,
            WelcomeIntent.OnNewVaultLocationClick,
            WelcomeIntent.OnNewVaultNameChange(NAME)
        ).forEach { send(viewModel, it) }

        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun `a missing vault can be located or removed`() = runWelcomeTest {
        fixture.store.recentVaults =
            listOf(
                fixture.recent(VaultFixture.ARCHIVE),
                fixture.recent(VaultFixture.NOTES)
            )

        fixture.addFolder(VaultFixture.WORK)
        fixture.folderPicker.nextPick = VaultFixture.WORK
        val viewModel = startedViewModel()

        send(
            viewModel,
            WelcomeIntent.OnRemoveRecentVaultClick(VaultFixture.NOTES)
        )

        send(
            viewModel,
            WelcomeIntent.OnLocateVaultClick(VaultFixture.ARCHIVE)
        )

        assertEquals(
            listOf(VaultFixture.WORK),
            viewModel.state.value.recentVaults
                .map { it.vault.path }
        )

        assertEquals(
            VaultFixture.WORK,
            viewModel.state.value.openedVault
                ?.path
        )
    }

    @Test
    fun `switching vault returns to the welcome screen with fresh recents`() = runWelcomeTest {
        fixture.addFolder(VaultFixture.NOTES)
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.NOTES))
        val viewModel = startedViewModel()

        send(viewModel, WelcomeIntent.OnSwitchVaultClick)

        assertNull(viewModel.state.value.openedVault)

        assertEquals(
            listOf(VaultFixture.NOTES),
            viewModel.state.value.recentVaults
                .map { it.vault.path }
        )
    }

    @Test
    fun `an unexpected failure shows the generic error and can be dismissed`() = runWelcomeTest {
        fixture.folderPicker.failure = IllegalStateException(FAILURE)
        val viewModel = startedViewModel()
        send(viewModel, WelcomeIntent.OnOpenFolderClick)
        val failed = viewModel.state.value
        send(viewModel, WelcomeIntent.OnErrorDismiss)
        assertTrue(failed.hasUnexpectedError)
        assertEquals(false, viewModel.state.value.hasUnexpectedError)
    }

    private fun runWelcomeTest(block: suspend TestScope.() -> Unit) = runTest(
        testDispatcher
    ) { block() }

    private fun TestScope.send(viewModel: WelcomeViewModel, intent: WelcomeIntent) {
        viewModel.onIntent(intent)
        advanceUntilIdle()
    }

    private fun TestScope.startedViewModel(
        preferences: AppPreferences = AppPreferences()
    ): WelcomeViewModel {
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
            FakeAppPreferencesStore(preferences),
            { folder ->
                fixture.fileSystem.filled += folder
                Outcome.Success(Unit)
            },
            fixture.importVault(WelcomeImportTest.NoImporter)
        )

        advanceUntilIdle()

        return viewModel
    }

    companion object {
        private const val FAILURE = "Dialog crashed"
        private const val INVALID_NAME = "a/b"
        private const val NAME = "Journal"
        private const val SUGGESTED_NAME = "My Notes"
    }
}
