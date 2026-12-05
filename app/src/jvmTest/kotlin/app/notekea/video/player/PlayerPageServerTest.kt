package app.notekea.video.player

import java.net.HttpURLConnection
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The player page's server on Windows, over a real socket: only its own path gives the page, on the loopback. */
class PlayerPageServerTest {
    @Test
    fun `the page is served at its own address on the loopback, and nothing else is`() {
        PlayerPageServer.start().use { server ->
            val address = server.serve(page = PAGE)
            val other = server.origin + "/other"

            assertTrue(actual = server.origin.startsWith(prefix = "http://127.0.0.1:"))

            assertEquals(
                expected = listOf(200 to PAGE, 404 to ""),
                actual = listOf(fetch(address = address), fetch(address = other))
            )
        }
    }

    @Test
    fun `the player page tells YouTube the origin it is served from`() {
        val page = YouTubePage.of(id = "dQw4w9WgXcQ", origin = "http://127.0.0.1:4242").orEmpty()
        assertTrue(actual = "origin=http://127.0.0.1:4242" in page)
    }

    private fun fetch(address: String): Pair<Int, String> {
        val connection = URI(address).toURL().openConnection() as HttpURLConnection
        val code = connection.responseCode
        val stream = if (code < ERRORS) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.readText().orEmpty()
        connection.disconnect()
        return code to body
    }

    private companion object {
        const val ERRORS = 400
        const val PAGE = "<!doctype html><p>player</p>"
    }
}
