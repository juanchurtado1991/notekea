package app.notekea.core.data

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

private const val PNG = "png"

/** The image encoded as PNG. */
internal fun BufferedImage.pngBytes(): ByteArray = ByteArrayOutputStream().use { output ->
    ImageIO.write(this, PNG, output)
    output.toByteArray()
}
