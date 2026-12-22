package app.notekea.sync.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** An address written with its token is kept, shown and logged without it. */
class RemoteAddressTest {
    @Test
    fun `a web address gives up the token written in it, any other address is kept as it is`() {
        val addresses = listOf(
            "https://ghp_secret@github.com/me/notes.git",
            "https://me:ghp_secret@github.com/me/notes.git",
            " https://github.com/me/notes.git ",
            "ssh://git@github.com/me/notes.git",
            "git@github.com:me/notes.git"
        )

        assertEquals(
            listOf(
                RemoteAddress("https://github.com/me/notes.git", "ghp_secret"),
                RemoteAddress("https://github.com/me/notes.git", "ghp_secret"),
                RemoteAddress("https://github.com/me/notes.git", null),
                RemoteAddress("ssh://git@github.com/me/notes.git", null),
                RemoteAddress("git@github.com:me/notes.git", null)
            ),
            addresses.map { RemoteAddress.of(it) }
        )
    }

    @Test
    fun `a token typed beside the address wins over the one written in it, a blank one does not`() {
        assertEquals(
            listOf("ghp_typed", "ghp_typed", "ghp_secret", null),
            listOf(
                RemoteAddress.of("https://ghp_secret@github.com/me/notes.git", "ghp_typed"),
                RemoteAddress.of("https://github.com/me/notes.git", "ghp_typed"),
                RemoteAddress.of("https://ghp_secret@github.com/me/notes.git", " "),
                RemoteAddress.of("https://github.com/me/notes.git", "")
            ).map { it.secret }
        )
    }
}
