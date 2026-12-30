package app.notekea.feature.sync.data

import app.notekea.core.common.AppDispatchers
import app.notekea.feature.sync.domain.TokenStore
import co.touchlab.kermit.Logger
import com.github.javakeyring.Keyring
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.withContext

class KeyringTokenStore(
    private val dispatchers: AppDispatchers,
    private val openKeyring: () -> Keyring = { Keyring.create() }
) : TokenStore {
    private val refused = ConcurrentHashMap<String, String>()

    override suspend fun read(remoteUrl: String): String? = refused[remoteUrl] ?: withKeyring {
        it.getPassword(SERVICE, remoteUrl)
    }

    override fun isUnkept(remoteUrl: String): Boolean = refused.containsKey(remoteUrl)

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
            // The class alone: a message could hold the token.
            logger.w { "The system's keychain could not be used: ${exception::class.simpleName}" }
            null
        }
    }

    private companion object {
        const val SERVICE = "Notekea sync"
        val logger = Logger.withTag("Sync")
    }
}
