package app.notekea.feature.sync.data

import app.notekea.core.platform.data.JvmAppDispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class KeyringTokenStoreTest {
    private val store = KeyringTokenStore(JvmAppDispatchers()) { error("No keychain here") }

    @Test
    fun `a token the keychain refuses is read back for its remote only, until it is deleted`() = runTest {
        store.save(URL, TOKEN)

        val read = listOf(store.read(URL), store.read(OTHER_URL))
        val unkept = listOf(store.isUnkept(URL), store.isUnkept(OTHER_URL))

        store.delete(URL)

        assertEquals(
            listOf(TOKEN, null, null) to listOf(true, false, false),
            read + store.read(URL) to unkept + store.isUnkept(URL)
        )
    }

    private companion object {
        const val URL = "https://github.com/ana/notes.git"
        const val OTHER_URL = "https://github.com/ana/recipes.git"
        const val TOKEN = "ghp_test"
    }
}
