package app.notekea.editor.data

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.platform.data.readCommand
import app.notekea.editor.domain.ClipboardReader
import app.notekea.editor.domain.FakeClipboardReader
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * On Wayland Java reads the clipboard through XWayland, which passes on text only or times out, so a copied
 * screenshot is read with `wl-paste` first; when it is missing (GNOME does not install it) the user is told to
 * install wl-clipboard.
 */
class WaylandClipboardReaderTest {
    private val png = encoded("png")
    private val jpeg = encoded("jpg")

    @Test
    fun `a screenshot is read with wl-paste, as PNG, before Java, which would wait seconds for it`() {
        val commands = mutableListOf<List<String>>()
        val java = WaitingClipboardReader("word")

        val reader = WaylandClipboardReader(java) { command ->
            commands += command

            if (command.last() == "--list-types") {
                "text/plain\nimage/png\n".encodeToByteArray()
            } else {
                png
            }
        }

        assertContentEquals(
            png,
            bytesOf(reader.image())
        )

        assertEquals(
            listOf(
                listOf("wl-paste", "--list-types"),
                listOf("wl-paste", "--no-newline", "--type", "image/png")
            ),
            commands
        )

        assertEquals(0, java.imageReads)

        assertEquals(
            "word",
            reader.text()
        )
    }

    @Test
    fun `cells copied from a spreadsheet are their text, an image copied from a browser is the image`() {
        val copied = listOf(
            "Eggs\t12",
            "Total:",
            null,
            "https://x.com/a.png",
            "data:image/png;base64,iVBORw0KGgo=",
            "blob:https://x.com/1f0",
            "file:///home/ana/a.png",
            "https://x.com/a.png?"
        )

        val pasted = copied.map { text ->
            val reader = WaylandClipboardReader(FakeClipboardReader(text = text)) { command ->
                if (command.last() == "--list-types") "text/html\nimage/png\n".encodeToByteArray() else png
            }

            bytesOf(reader.image()) != null
        }

        assertEquals(listOf(false, false) + List(6) { true }, pasted)
    }

    @Test
    fun `another image type becomes PNG, and with no image or no wl-paste Java is asked`() {
        val jpegOnly = WaylandClipboardReader(FakeClipboardReader()) { command ->
            if (command.last() == "--list-types") "image/jpeg".encodeToByteArray() else jpeg
        }

        val converted = ImageIO.read(ByteArrayInputStream(bytesOf(jpegOnly.image())))

        assertEquals(
            listOf(4, 3),
            listOf(converted.width, converted.height)
        )

        assertNull(
            bytesOf(
                WaylandClipboardReader(FakeClipboardReader()) {
                    "text/plain".encodeToByteArray()
                }.image()
            )
        )

        assertNull(
            bytesOf(
                WaylandClipboardReader(FakeClipboardReader()) { null }.image()
            )
        )

        assertContentEquals(
            png,
            bytesOf(
                WaylandClipboardReader(FakeClipboardReader(png)) {
                    null
                }.image()
            )
        )
    }

    @Test
    fun `an image Java cannot give asks to install wl-clipboard when wl-paste is missing, else is unreadable`() {
        val missing = WaylandClipboardReader(WaitingClipboardReader("word")) { null }

        val installedButEmpty = WaylandClipboardReader(WaitingClipboardReader("word")) { command ->
            if (command.last() == "--version") {
                "wl-clipboard 2.2.1".encodeToByteArray()
            } else {
                null
            }
        }

        assertEquals(
            listOf<Outcome<ByteArray?, NotesError>>(
                Outcome.Failure(NotesError.ClipboardToolMissing("wl-clipboard")),
                Outcome.Failure(NotesError.ClipboardImageUnreadable)
            ),
            listOf(missing.image(), installedButEmpty.image())
        )
    }

    @Test
    fun `readCommand returns what a command printed, and null when it fails or does not exist`() {
        val java = ProcessHandle
            .current()
            .info()
            .command()
            .get()

        assertTrue(
            readCommand(listOf(java, "--version"))
                ?.decodeToString()
                .orEmpty()
                .isNotBlank()
        )

        assertNull(readCommand(listOf(java, "--no-such-option")))
        assertNull(readCommand(listOf("notekea-no-such-command")))
    }

    private fun bytesOf(image: Outcome<ByteArray?, NotesError>): ByteArray? = (image as Outcome.Success).value

    private fun encoded(format: String): ByteArray = ByteArrayOutputStream().use { output ->
        ImageIO.write(BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB), format, output)
        output.toByteArray()
    }

    /** Java's clipboard on XWayland with the window focused: it offers the image, then times out reading it. */
    private class WaitingClipboardReader(private val text: String) : ClipboardReader {
        var imageReads = 0

        override fun image(): Outcome<ByteArray?, NotesError> {
            imageReads++
            return Outcome.Failure(NotesError.ClipboardImageUnreadable)
        }

        override fun text(): String = text
    }
}
