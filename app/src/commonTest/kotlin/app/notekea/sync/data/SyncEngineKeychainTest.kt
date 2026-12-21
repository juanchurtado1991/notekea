package app.notekea.sync.data

import app.notekea.core.domain.Outcome
import app.notekea.sync.domain.FakeGitRepository
import app.notekea.sync.domain.FakeSyncSettingsStore
import app.notekea.sync.domain.SyncSettings
import app.notekea.sync.domain.TokenStore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A keychain that cannot keep a token (Linux without a Secret Service, code review 2026-12-11): connecting went out
 * with no token, so a private repository refused it, and the good token was taken for a wrong one.
 */
class SyncEngineKeychainTest {
    private val repository = FakeGitRepository()

    // What KeyringTokenStore does when the keychain cannot be reached: nothing saved, none read.
    private val keychain = object : TokenStore {
        override suspend fun read(remoteUrl: String): String? = null

        override suspend fun save(remoteUrl: String, token: String) = Unit

        override suspend fun delete(remoteUrl: String) = Unit
    }

    @Test
    fun `a token the keychain cannot keep is still sent when connecting`() = runTest {
        val engine = SyncEngine(
            vaultPath = VAULT,
            repository = repository,
            tokens = keychain,
            settingsStore = FakeSyncSettingsStore(),
            edits = { MutableSharedFlow<Unit>() },
            scope = backgroundScope
        )

        val connected = engine.connect(settings = SyncSettings(remoteUrl = URL), token = TOKEN)

        assertEquals(
            expected = listOf<Any?>(Outcome.Success(value = Unit), "connect $URL $TOKEN"),
            actual = listOf(connected, repository.calls.firstOrNull { it.startsWith("connect") })
        )
    }

    private companion object {
        const val VAULT = "/vault"
        const val URL = "https://github.com/ana/notes.git"
        const val TOKEN = "ghp_test"
    }
}
