package app.notekea.core.platform.data

import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertSame

class JvmAppDispatchersTest {
    private val dispatchers = JvmAppDispatchers()

    @Test
    fun `background dispatchers map to the coroutine defaults`() {
        assertSame(Dispatchers.Default, dispatchers.default)
        assertSame(Dispatchers.IO, dispatchers.io)
    }

    @Test
    fun `main dispatcher is the desktop main dispatcher`() {
        assertSame(Dispatchers.Main, dispatchers.main)
    }
}
