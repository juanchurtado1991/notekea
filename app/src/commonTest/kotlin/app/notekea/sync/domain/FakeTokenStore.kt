package app.notekea.sync.domain

/** The keychain, in memory; while [isLocked], saving throws as a keychain that refuses does. */
class FakeTokenStore : TokenStore {
    val tokens = mutableMapOf<String, String>()
    var isLocked = false

    override suspend fun read(remoteUrl: String): String? = tokens[remoteUrl]

    override suspend fun save(remoteUrl: String, token: String) {
        check(value = !isLocked) { "The keychain is locked" }
        tokens[remoteUrl] = token
    }

    override suspend fun delete(remoteUrl: String) {
        tokens -= remoteUrl
    }
}
