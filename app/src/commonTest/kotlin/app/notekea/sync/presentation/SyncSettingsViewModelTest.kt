package app.notekea.sync.presentation

import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.sync.data.SyncEngine
import app.notekea.sync.domain.FakeGitRepository
import app.notekea.sync.domain.FakeSyncSettingsStore
import app.notekea.sync.domain.FakeTokenStore
import app.notekea.sync.domain.SyncError
import app.notekea.sync.domain.SyncSettings
import app.notekea.sync.domain.SyncStatus
import app.notekea.sync.domain.VaultSyncs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/** Settings → Sync: what address it takes, what connecting keeps, and Stop syncing. */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncSettingsViewModelTest : ViewModelTestBase() {
    private val repository = FakeGitRepository()
    private val tokens = FakeTokenStore()
    private val settings = FakeSyncSettingsStore()

    private var vaultBytes = 0L

    private fun TestScope.viewModel(vaultPath: String? = VAULT): SyncSettingsViewModel {
        val engine = SyncEngine(
            VAULT,
            repository,
            tokens,
            settings,
            { emptyFlow() },
            backgroundScope
        )

        return SyncSettingsViewModel(
            VaultSyncs { engine },
            settings,
            tokens,
            { vaultBytes },
            vaultPath
        )
    }

    private fun TestScope.connect(
        viewModel: SyncSettingsViewModel,
        url: String,
        token: String = ""
    ): SyncSettingsState {
        viewModel.onIntent(SyncSettingsIntent.OnUrlChange(url))
        viewModel.onIntent(SyncSettingsIntent.OnTokenChange(token))
        viewModel.onIntent(SyncSettingsIntent.OnConnect)
        advanceTimeBy(1.seconds)
        runCurrent()
        return viewModel.state.value
    }

    @Test
    fun `an https or a local address connects, anything else is refused before trying`() = runTest(testDispatcher) {
        val refused = connect(viewModel(), "git@github.com:ana/notes.git")

        val https = connect(
            viewModel(),
            "https://example.com/notes.git",
            "secret"
        )

        val local = connect(viewModel(), "file:/home/ana/remote.git")

        assertEquals(
            listOf<Any?>(
                SyncError.BadAddress,
                false,
                null,
                true,
                "secret",
                "",
                null,
                true
            ),
            listOf(
                refused.error,
                refused.isConnected,
                https.error,
                https.isConnected,
                tokens.tokens["https://example.com/notes.git"],
                https.token,
                local.error,
                local.isConnected
            )
        )
    }

    @Test
    fun `an address written with its token shows without it, and the token as saved`() = runTest(testDispatcher) {
        val state = connect(viewModel(), "https://secret@example.com/notes.git")

        assertEquals(
            listOf<Any?>(URL, true, "secret"),
            listOf(state.url, state.hasToken, tokens.tokens[URL])
        )
    }

    @Test
    fun `a refused token is told, and Stop syncing forgets the vault's settings`() = runTest(testDispatcher) {
        repository.connectError = SyncError.AuthFailed
        val viewModel = viewModel()

        val refused = connect(viewModel, URL, "wrong")

        repository.connectError = null

        connect(viewModel, URL, "right")

        viewModel.onIntent(SyncSettingsIntent.OnDisconnect)
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(
            listOf<Any?>(
                SyncError.AuthFailed,
                SyncStatus.NotConfigured,
                null,
                false
            ),
            listOf(
                refused.error,
                viewModel.state.value.status,
                settings.settings[VAULT],
                viewModel.state.value.isConnected
            )
        )
    }

    @Test
    fun `without a vault there is nothing to sync, and a synced vault shows its settings`() = runTest(testDispatcher) {
        settings.settings[VAULT] = SyncSettings(
            URL,
            false,
            15
        )

        tokens.tokens[URL] = "secret"
        val none = viewModel(null)
        val synced = viewModel()
        runCurrent()

        assertEquals(
            listOf<Any?>(false, URL, false, 15, true),
            listOf(
                none.state.value.hasVault,
                synced.state.value.url,
                synced.state.value.isAuto,
                synced.state.value.intervalMinutes,
                synced.state.value.hasToken
            )
        )
    }

    // The developer's request of 2026-11-11: a vault over 1 GB is warned of before GitHub only, never kept on this
    // computer or synced elsewhere.
    @Test
    fun `a vault over a gigabyte is warned of with a GitHub address only`() = runTest(testDispatcher) {
        vaultBytes = 1_400_000_000L
        val viewModel = viewModel()
        runCurrent()

        val warned = listOf("", "file:///home/me/remote.git", URL_ON_GITLAB, URL_ON_GITHUB)
            .map {
                viewModel.onIntent(SyncSettingsIntent.OnUrlChange(it))
                viewModel.state.value.isTooLargeForGitHub
            }

        // Stop syncing keeps the size: it is read once, when the vault opens.
        viewModel.onIntent(SyncSettingsIntent.OnDisconnect)
        runCurrent()
        viewModel.onIntent(SyncSettingsIntent.OnUrlChange(URL_ON_GITHUB))
        val afterDisconnect = viewModel.state.value.isTooLargeForGitHub

        vaultBytes = 900_000_000L
        val small = viewModel()
        runCurrent()
        small.onIntent(SyncSettingsIntent.OnUrlChange(URL_ON_GITHUB))

        assertEquals(
            listOf(false, false, false, true, true, false),
            warned + afterDisconnect + small.state.value.isTooLargeForGitHub
        )
    }

    // Code review of 2026-11-11: an address typed but not connected was saved by a change of auto-sync, and the
    // token was then looked up under it.
    @Test
    fun `a change of auto-sync keeps the address it is connected to, not one only typed`() = runTest(testDispatcher) {
        val viewModel = viewModel()

        connect(viewModel, "https://example.com/notes.git", "secret")

        viewModel.onIntent(SyncSettingsIntent.OnUrlChange("https://example.com/other.git"))
        viewModel.onIntent(SyncSettingsIntent.OnAutoToggle)
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(
            SyncSettings(
                "https://example.com/notes.git",
                false
            ),
            settings.read(VAULT)
        )
    }

    @Test
    fun `Connect can be clicked again after connecting threw`() = runTest(testDispatcher) {
        tokens.isLocked = true
        val state = connect(viewModel(), URL, "secret")
        assertEquals(false, state.isBusy)
    }

    private companion object {
        const val VAULT = "/vaults/Notes"
        const val URL = "https://example.com/notes.git"
        const val URL_ON_GITHUB = "https://github.com/ana/notes.git"
        const val URL_ON_GITLAB = "https://gitlab.com/ana/notes.git"
    }
}
