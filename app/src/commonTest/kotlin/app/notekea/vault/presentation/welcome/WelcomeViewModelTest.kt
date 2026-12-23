package app.notekea.vault.presentation.welcome

import app.notekea.core.preferences.domain.AppPreferences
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
    fun `startup reopens the last vault`() = runTest(testDispatcher) {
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
    fun `startup shows the welcome screen when General says not to reopen the last vault`() = runTest(testDispatcher) {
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
    fun `the sample vault opens from a fresh copy in Documents, a second one numbered`() = runTest(testDispatcher) {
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
    fun `without recents the welcome screen shows only its actions`() = runTest(testDispatcher) {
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
    fun `a missing last vault stays in the list instead of showing an error`() = runTest(testDispatcher) {
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.ARCHIVE))

        val state = startedViewModel().state.value

        assertNull(state.openedVault)
        assertNull(state.error)

        assertTrue(
            state.recentVaults.single().isMissing
        )
    }

    @Test
    fun `a picked folder opens and joins the recent list`() = runTest(testDispatcher) {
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
    fun `cancelling the picker changes nothing`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        val before = viewModel.state.value
        send(viewModel, WelcomeIntent.OnOpenFolderClick)
        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun `a permission error is shown until dismissed`() = runTest(testDispatcher) {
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
    fun `creating a vault suggests a name and location, then opens it`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()

        send(
            viewModel,
            WelcomeIntent.OnCreateVaultClick(SUGGESTED_NAME)
        )

        val suggested = viewModel.state.value.panel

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

        assertNull(viewModel.state.value.panel)
    }

    @Test
    fun `the new vault location can be changed with the picker`() = runTest(testDispatcher) {
        fixture.folderPicker.nextPick = VaultFixture.WORK
        val viewModel = startedViewModel()

        send(
            viewModel,
            WelcomeIntent.OnCreateVaultClick(SUGGESTED_NAME)
        )

        send(viewModel, WelcomeIntent.OnNewVaultLocationClick)

        assertEquals(
            VaultFixture.WORK,
            (viewModel.state.value.panel as? NewVaultForm)?.parentPath
        )

        assertEquals(
            listOf<String?>(FakeVaultFileSystem.DEFAULT_PARENT),
            fixture.folderPicker.initialPaths
        )
    }

    @Test
    fun `an invalid name keeps the form open with an error, and cancel closes it`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()

        send(
            viewModel,
            WelcomeIntent.OnCreateVaultClick(INVALID_NAME)
        )

        send(viewModel, WelcomeIntent.OnNewVaultConfirm)

        val failed = viewModel.state.value

        send(viewModel, WelcomeIntent.OnNewVaultCancel)

        assertEquals(VaultError.InvalidName, failed.error)

        assertEquals(INVALID_NAME, (failed.panel as? NewVaultForm)?.name)

        assertNull(viewModel.state.value.panel)
    }

    @Test
    fun `editing the name clears its error`() = runTest(testDispatcher) {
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
    fun `form intents without an open form are ignored`() = runTest(testDispatcher) {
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
    fun `a missing vault can be located or removed`() = runTest(testDispatcher) {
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
    fun `switching vault returns to the welcome screen with fresh recents`() = runTest(testDispatcher) {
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
    fun `another folder takes the open vault's place only once its text is kept or given up`() =
        runTest(testDispatcher) {
            val viewModel = viewModelWithNotesOpen()
            val guard = viewModel.openVaultGuard
            guard.register(false) { false }

            send(viewModel, WelcomeIntent.OnOpenFolderClick)
            val asked = viewModel.state.value.openedVault
                ?.path

            guard.question?.complete(false)
            advanceUntilIdle()
            val kept = viewModel.state.value

            send(viewModel, WelcomeIntent.OnOpenFolderClick)
            guard.question?.complete(true)
            advanceUntilIdle()

            assertEquals(
                listOf<Any?>(VaultFixture.NOTES, VaultFixture.NOTES, false, VaultFixture.WORK),
                listOf(
                    asked,
                    kept.openedVault?.path,
                    kept.isBusy,
                    viewModel.state.value.openedVault
                        ?.path
                )
            )
        }

    @Test
    fun `a folder that was not picked leaves the open vault unasked`() = runTest(testDispatcher) {
        val viewModel = viewModelWithNotesOpen()
        fixture.folderPicker.nextPick = null
        var asked = 0
        viewModel.openVaultGuard.register(false) { asked++ < 0 }

        send(viewModel, WelcomeIntent.OnOpenFolderClick)

        assertEquals(0, asked)
    }

    @Test
    fun `two folders picked at once leave the open vault once`() = runTest(testDispatcher) {
        val viewModel = viewModelWithNotesOpen()
        var asked = 0
        viewModel.openVaultGuard.register(false) { asked++ < 0 }

        viewModel.onIntent(WelcomeIntent.OnOpenFolderClick)
        send(viewModel, WelcomeIntent.OnOpenFolderClick)

        assertEquals(1, asked)
    }

    @Test
    fun `closing the vault waits for its text as opening another does`() = runTest(testDispatcher) {
        val viewModel = viewModelWithNotesOpen()
        viewModel.openVaultGuard.register(false) { false }

        send(viewModel, WelcomeIntent.OnSwitchVaultClick)
        viewModel.openVaultGuard.question?.complete(false)
        advanceUntilIdle()

        assertEquals(
            VaultFixture.NOTES,
            viewModel.state.value.openedVault
                ?.path
        )
    }

    @Test
    fun `an unexpected failure shows the generic error and can be dismissed`() = runTest(testDispatcher) {
        fixture.folderPicker.failure = IllegalStateException(FAILURE)
        val viewModel = startedViewModel()
        send(viewModel, WelcomeIntent.OnOpenFolderClick)
        val failed = viewModel.state.value
        send(viewModel, WelcomeIntent.OnErrorDismiss)
        assertTrue(failed.hasUnexpectedError)
        assertEquals(false, viewModel.state.value.hasUnexpectedError)
    }

    private fun TestScope.send(viewModel: WelcomeViewModel, intent: WelcomeIntent) {
        viewModel.onIntent(intent)
        advanceUntilIdle()
    }

    /** Notes is open, and the next folder picked is Work. */
    private fun TestScope.viewModelWithNotesOpen(): WelcomeViewModel {
        fixture.addFolder(VaultFixture.NOTES)
        fixture.addFolder(VaultFixture.WORK)
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.NOTES))
        fixture.folderPicker.nextPick = VaultFixture.WORK

        return startedViewModel()
    }

    private fun TestScope.startedViewModel(preferences: AppPreferences = AppPreferences()): WelcomeViewModel =
        welcomeOver(fixture, preferences)

    companion object {
        private const val FAILURE = "Dialog crashed"
        private const val INVALID_NAME = "a/b"
        private const val NAME = "Journal"
        private const val SUGGESTED_NAME = "My Notes"
    }
}
