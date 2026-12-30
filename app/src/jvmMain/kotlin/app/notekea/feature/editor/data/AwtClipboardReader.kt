package app.notekea.feature.editor.data

import app.notekea.core.common.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.platform.data.pngBytes
import app.notekea.feature.editor.domain.attachments.ClipboardReader
import app.notekea.feature.editor.domain.attachments.PicturedText
import java.awt.HeadlessException
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.Clipboard
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.image.BufferedImage
import java.io.IOException
import kotlin.time.Duration

/** A busy clipboard reads as empty. */
class AwtClipboardReader(
    selectionTimeout: Duration? = null,
    private val systemClipboard: () -> Clipboard = { Toolkit.getDefaultToolkit().systemClipboard }
) : ClipboardReader {
    init {
        selectionTimeout?.let {
            System.setProperty(SELECTION_TIMEOUT_PROPERTY, it.inWholeMilliseconds.toString())
        }
    }

    override fun image(): Outcome<ByteArray?, NotesError> {
        val clipboard = clipboard() ?: return Outcome.Success(null)
        if (!isAvailable(DataFlavor.imageFlavor)) return Outcome.Success(null)
        if (PicturedText.isIt(HTML_FLAVORS.any(::isAvailable), ::text)) return Outcome.Success(null)

        val image = try {
            clipboard.getData(DataFlavor.imageFlavor) as? Image
        } catch (_: IOException) {
            return Outcome.Failure(NotesError.ClipboardImageUnreadable)
        } catch (_: UnsupportedFlavorException) {
            null
        } catch (_: IllegalStateException) {
            null
        } ?: return Outcome.Success(null)

        return Outcome.Success(png(image))
    }

    override fun text(): String? = try {
        clipboard()
            ?.takeIf { isAvailable(DataFlavor.stringFlavor) }
            ?.getData(DataFlavor.stringFlavor) as? String
    } catch (_: IOException) {
        null
    } catch (_: UnsupportedFlavorException) {
        null
    } catch (_: IllegalStateException) {
        null
    }

    private fun png(image: Image): ByteArray? {
        val width = image.getWidth(null)
        val height = image.getHeight(null)
        if (width <= 0 || height <= 0) return null

        val buffered = image as? BufferedImage
            ?: BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB).also {
                it.createGraphics().apply {
                    drawImage(image, 0, 0, null)
                    dispose()
                }
            }

        return buffered.pngBytes()
    }

    private fun isAvailable(flavor: DataFlavor): Boolean = try {
        clipboard()?.isDataFlavorAvailable(flavor) == true
    } catch (_: IllegalStateException) {
        false
    }

    private fun clipboard() = try {
        systemClipboard()
    } catch (_: HeadlessException) {
        null
    }

    companion object {
        private const val SELECTION_TIMEOUT_PROPERTY = "sun.awt.datatransfer.timeout"

        private val HTML_FLAVORS =
            listOf(DataFlavor.allHtmlFlavor, DataFlavor.fragmentHtmlFlavor, DataFlavor.selectionHtmlFlavor)
    }
}
