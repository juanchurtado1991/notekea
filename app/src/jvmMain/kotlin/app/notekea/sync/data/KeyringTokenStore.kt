package app.notekea.sync.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.sync.domain.TokenStore
import co.touchlab.kermit.Logger
import com.github.javakeyring.Keyring
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * [TokenStore] in the system's keychain (java-keyring: Keychain on macOS, Credential Manager on Windows, the Secret
 * Service on Linux), one entry per remote. A token the keychain refuses is kept in memory until the app closes.
 */
class KeyringTokenStore(
    private val dispatchers: AppDispatchers,
    private val openKeyring: () -> Keyring = { Keyring.create() }
) : TokenStore {
    private val refused = ConcurrentHashMap<String, String>()

    override suspend fun read(remoteUrl: String): String? = refused[remoteUrl] ?: withKeyring {
        it.getPassword(SERVICE, remoteUrl)
    }

    override suspend fun save(remoteUrl: String, token: String) {
        val isKept = withKeyring { it.setPassword(SERVICE, remoteUrl, token) } != null
        if (isKept) refused.remove(remoteUrl) else refused[remoteUrl] = token
    }

    override suspend fun delete(remoteUrl: String) {
        refused.remove(remoteUrl)
        withKeyring { it.deletePassword(SERVICE, remoteUrl) }
    }

    private suspend fun <T> withKeyring(block: (Keyring) -> T): T? = withContext(dispatchers.io) {
        try {
            openKeyring().use { block(it) }
        } catch (exception: Exception) {
            // Said in the log, never with the token: a keychain that refuses looked like a wrong token.
            logger.w { "The system's keychain could not be used: ${exception::class.simpleName}" }
            null
        }
    }

    private companion object {
        const val SERVICE = "Notekea sync"
        val logger = Logger.withTag("Sync")
    }
}
