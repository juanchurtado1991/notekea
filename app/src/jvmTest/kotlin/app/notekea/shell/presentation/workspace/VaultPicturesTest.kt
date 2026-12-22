package app.notekea.shell.presentation.workspace

import androidx.compose.ui.unit.IntSize
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.FakeAttachmentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

/** Photos are kept at the size shown and decoded few at a time, whole ones taking tens of megabytes each. */
class VaultPicturesTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = CountingStore()
    private val pictures = VaultPictures(VAULT, store, FakeAppDispatchers(dispatcher))

    @Test
    fun `a photo is kept as wide as its tab shows it, and still tells its own size`() = runTest(dispatcher) {
        val preview = pictures.preview(file(PHOTO.value))

        assertEquals(
            listOf(IntSize(VaultPictures.PREVIEW_PIXELS, VaultPictures.PREVIEW_PIXELS / 2), IntSize(WIDE, WIDE / 2)),
            listOf(preview.image?.let { IntSize(it.width, it.height) }, preview.size)
        )
    }

    @Test
    fun `many cards read their pictures few at a time, each at the card's size`() = runTest(dispatcher) {
        val widths = List(CARDS) {
            async { pictures.cover(PHOTO, IntSize(CARD, CARD / 2))?.width }
        }.awaitAll()

        assertEquals(
            List(CARDS) { CARD } to VaultPictures.AT_ONCE,
            widths to store.mostAtOnce
        )
    }

    /** Counts the reads under way, each taking a moment as the disk does. */
    private class CountingStore(
        private val files: FakeAttachmentStore = FakeAttachmentStore()
    ) : AttachmentStore by files {
        private var underWay = 0
        var mostAtOnce = 0

        init {
            files.contents[PHOTO] = png(WIDE, WIDE / 2)
        }

        override suspend fun read(vaultPath: String, path: RelativePath): Outcome<ByteArray, NotesError> {
            underWay++
            mostAtOnce = maxOf(mostAtOnce, underWay)
            delay(1)
            return files.read(vaultPath, path).also { underWay-- }
        }
    }

    private companion object {
        val PHOTO = RelativePath("photo.png")
        const val WIDE = 3_000
        const val CARD = 336
        const val CARDS = 10

        fun png(width: Int, height: Int): ByteArray = ByteArrayOutputStream()
            .also { ImageIO.write(BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", it) }
            .toByteArray()
    }
}
