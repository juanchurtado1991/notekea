package app.notekea.search.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** A note's text fingerprint: the same for the same text, another for any change. */
class ContentHashTest {
    @Test
    fun `the same text has the same fingerprint, a one-letter change another`() {
        val text = "# Arepas\nCorn dough."

        assertEquals(
            ContentHash.of(text),
            ContentHash.of("# Arepas\nCorn dough.")
        )

        assertNotEquals(
            ContentHash.of(text),
            ContentHash.of("# Arepas\nCorn dougH.")
        )

        assertNotEquals(
            ContentHash.of(""),
            ContentHash.of(" ")
        )
    }
}
