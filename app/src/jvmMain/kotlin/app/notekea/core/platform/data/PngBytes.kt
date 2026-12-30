package app.notekea.core.platform.data

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

private const val PNG = "png"

internal fun BufferedImage.pngBytes(): ByteArray = ByteArrayOutputStream().use { output ->
    ImageIO.write(this, PNG, output)
    output.toByteArray()
}
