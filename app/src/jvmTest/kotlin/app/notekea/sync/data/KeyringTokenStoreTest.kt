package app.notekea.sync.data

import app.notekea.core.data.JvmAppDispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A computer with no keychain (Linux without a Secret Service) still syncs a private repository while the app runs. */
class KeyringTokenStoreTest {
    private val store = KeyringTokenStore(JvmAppDispatchers()) { error("No keychain here") }

    @Test
    fun `a token the keychain refuses is read back for its remote only, until it is deleted`() = runTest {
        store.save(URL, TOKEN)

        val read = listOf(store.read(URL), store.read(OTHER_URL))

        store.delete(URL)

        assertEquals(
            listOf(TOKEN, null, null),
            read + store.read(URL)
        )
    }

    private companion object {
        const val URL = "https://github.com/ana/notes.git"
        const val OTHER_URL = "https://github.com/ana/recipes.git"
        const val TOKEN = "ghp_test"
    }
}
