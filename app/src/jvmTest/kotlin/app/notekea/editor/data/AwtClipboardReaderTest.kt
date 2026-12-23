package app.notekea.editor.data

import app.notekea.core.domain.Outcome
import java.awt.datatransfer.Clipboard
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.image.BufferedImage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/** What Java's clipboard holds, and how long its owner is waited for. */
class AwtClipboardReaderTest {
    // On Wayland the clipboard may never give its image.
    @Test
    fun `a selection timeout makes Java give up on a clipboard owner after it, instead of ten seconds`() {
        val previous = System.getProperty(TIMEOUT_PROPERTY)

        try {
            AwtClipboardReader(1.seconds)

            assertEquals(
                "1000",
                System.getProperty(TIMEOUT_PROPERTY)
            )
        } finally {
            if (previous == null) {
                System.clearProperty(TIMEOUT_PROPERTY)
            } else {
                System.setProperty(TIMEOUT_PROPERTY, previous)
            }
        }
    }

    @Test
    fun `cells copied from a spreadsheet are their text, an image copied from a browser is the image`() {
        val html = "<table><tr><td>Eggs</td></tr></table>"
        val image = "<img src=\"https://x.com/a.png\">"

        assertEquals(
            listOf(false, false, true, true, true, true, true),
            listOf(
                mapOf(IMAGE to picture, TEXT to "Eggs\t12", HTML to html),
                mapOf(IMAGE to picture, TEXT to "Total:", HTML to html),
                mapOf(IMAGE to picture, HTML to image),
                mapOf(IMAGE to picture, TEXT to "https://x.com/a.png", HTML to image),
                mapOf(IMAGE to picture, TEXT to "data:image/png;base64,iVBORw0KGgo=", HTML to image),
                mapOf(IMAGE to picture, TEXT to "https://x.com/a.png?", HTML to image),
                mapOf(IMAGE to picture, TEXT to "/home/ana/a.png")
            ).map(::isImagePasted)
        )
    }

    private fun isImagePasted(copied: Map<DataFlavor, Any>): Boolean {
        val clipboard = Clipboard("test").apply { setContents(Copied(copied), null) }
        val image = AwtClipboardReader(systemClipboard = { clipboard }).image()
        return (image as Outcome.Success).value != null
    }

    /** What an app puts on the clipboard: the same thing in several flavors. */
    private class Copied(private val flavors: Map<DataFlavor, Any>) : Transferable {
        override fun getTransferDataFlavors(): Array<DataFlavor> = flavors.keys.toTypedArray()

        override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor in flavors

        override fun getTransferData(flavor: DataFlavor): Any =
            flavors[flavor] ?: throw UnsupportedFlavorException(flavor)
    }

    companion object {
        private val IMAGE = DataFlavor.imageFlavor
        private val TEXT = DataFlavor.stringFlavor
        private val HTML = DataFlavor.allHtmlFlavor
        private val picture = BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB)
        private const val TIMEOUT_PROPERTY = "sun.awt.datatransfer.timeout"
    }
}
