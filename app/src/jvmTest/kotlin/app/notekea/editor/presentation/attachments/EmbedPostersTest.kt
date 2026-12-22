package app.notekea.editor.presentation.attachments

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The pictures of the PDFs and videos a note embeds. */
@OptIn(ExperimentalPathApi::class)
class EmbedPostersTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val vault = Files.createTempDirectory(TEMP_PREFIX)
    private val asked = mutableListOf<String>()

    @AfterTest
    fun deleteVault() {
        vault.deleteRecursively()
    }

    @Test
    fun `a PDF and a video get their picture once made, each asked for once, and a zip gets none`() =
        runTest(testDispatcher) {
            listOf("menu.pdf", "trip.mp4", "bag.zip").forEach {
                Files.write(vault.resolve(it), byteArrayOf(1))
            }

            val attachments = attachments()
            val note = RelativePath("Menu.md")
            val text = "![[menu.pdf]]\n![[trip.mp4]]\n![[bag.zip]]\n"

            val before = attachments.viewsOf(note, text)

            val made = attachments.makePosters(before)

            val after = attachments.viewsOf(note, text)

            val again = attachments.makePosters(after)

            assertEquals(
                listOf<Any>(
                    listOf(false, false, false),
                    true,
                    listOf(true, true, false),
                    false,
                    listOf("menu.pdf", "trip.mp4")
                ),
                listOf(
                    before.map { it.image != null },
                    made,
                    after.map { it.image != null },
                    again,
                    asked
                )
            )
        }

    private fun pictured(views: List<AttachmentView>): List<Boolean> = views.map {
        it.image != null
    }

    private fun attachments() = onDiskAttachments(vault, dispatchers) { _, path ->
        asked += path.value
        PICTURE
    }

    companion object {
        private const val TEMP_PREFIX = "notekea-posters"

        private val PICTURE = ByteArrayOutputStream().use { bytes ->
            ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", bytes)
            bytes.toByteArray()
        }
    }
}
