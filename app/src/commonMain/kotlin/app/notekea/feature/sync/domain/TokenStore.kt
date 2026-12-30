package app.notekea.feature.sync.domain

/** A saved token is read back while the app runs, even when the keychain refused it. */
interface TokenStore {
    suspend fun read(remoteUrl: String): String?

    fun isUnkept(remoteUrl: String): Boolean

    suspend fun save(remoteUrl: String, token: String)

    suspend fun delete(remoteUrl: String)
}
