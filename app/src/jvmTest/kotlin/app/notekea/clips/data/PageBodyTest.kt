package app.notekea.clips.data

import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.test.runTest
import java.io.IOException
import java.nio.charset.Charset
import kotlin.test.Test
import kotlin.test.assertEquals

/** A page's body as text, read from its stream with no network. */
class PageBodyTest {
    private suspend fun read(
        bytes: ByteArray,
        declaredCharset: Charset? = null,
        maxBytes: Int = MAX
    ): String? = PageBody.read(
        ByteReadChannel(bytes),
        declaredLength = null,
        declaredCharset = declaredCharset,
        maxBytes = maxBytes
    )

    // E5: the cap was checked after `get` had the whole body in memory. A length declared over it is refused before
    // reading, and a stream over it stops there, without waiting for its end (this one never ends).
    @Test
    fun `a body over the cap is refused by its declared length, or as soon as the stream passes it`() = runTest {
        val endless = ByteChannel(true)
        endless.writeFully(ByteArray(MAX + 1))

        val declared = PageBody.read(
            ByteReadChannel(ByteArray(0)),
            declaredLength = MAX + 1L,
            declaredCharset = null,
            maxBytes = MAX
        )

        val streamed = PageBody.read(
            endless,
            declaredLength = null,
            declaredCharset = null,
            maxBytes = MAX
        )

        assertEquals(
            listOf(null, null, "x".repeat(MAX)),
            listOf(
                declared,
                streamed,
                read("x".repeat(MAX).toByteArray())
            )
        )
    }

    @Test
    fun `a body cut by a failure is that failure, not a shorter page`() = runTest {
        val cut = ByteChannel(true)
        cut.writeFully("<p>Half".toByteArray())
        cut.cancel(IOException(CUT))

        val failure = runCatching {
            PageBody.read(cut, declaredLength = null, declaredCharset = null, maxBytes = PAGE)
        }.exceptionOrNull()

        assertEquals(true, failure is IOException)
    }

    // E11: with no charset in the HTTP header, an older site's Latin-1 page lost its accents to UTF-8.
    @Test
    fun `with no charset in the header the page's meta names it, the header wins, UTF-8 is the default`() = runTest {
        val meta = "<meta charset=\"iso-8859-1\"><p>café</p>"

        val equiv = "<meta http-equiv=\"Content-Type\" content=\"text/html; charset=windows-1252\">ñ"

        assertEquals(
            listOf(meta, equiv, "<p>café</p>", "<p>café</p>"),
            listOf(
                read(
                    meta.toByteArray(Charsets.ISO_8859_1),
                    maxBytes = PAGE
                ),
                read(
                    equiv.toByteArray(Charsets.ISO_8859_1),
                    maxBytes = PAGE
                ),
                read(
                    "<p>café</p>".toByteArray(Charsets.ISO_8859_1),
                    Charsets.ISO_8859_1
                ),
                read("<p>café</p>".toByteArray(Charsets.UTF_8))
            )
        )
    }

    // Kept as sent, a page's code never read the same as its note, and every update rewrote it.
    @Test
    fun `a page's Windows line endings are read as line feeds`() = runTest {
        assertEquals("<pre>a\nb</pre>", read("<pre>a\r\nb</pre>".toByteArray(), maxBytes = PAGE))
    }

    private companion object {
        const val CUT = "Connection reset"
        const val MAX = 16
        const val PAGE = 1_024
    }
}
