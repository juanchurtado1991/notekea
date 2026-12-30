package app.notekea.feature.sync.domain

class FakeTokenStore : TokenStore {
    val tokens = mutableMapOf<String, String>()
    var isLocked = false
    var isRefusing = false

    override suspend fun read(remoteUrl: String): String? = tokens[remoteUrl]

    override fun isUnkept(remoteUrl: String): Boolean = isRefusing && remoteUrl in tokens

    override suspend fun save(remoteUrl: String, token: String) {
        check(!isLocked) { "The keychain is locked" }
        tokens[remoteUrl] = token
    }

    override suspend fun delete(remoteUrl: String) {
        tokens -= remoteUrl
    }
}
