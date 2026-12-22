package app.notekea.editor.presentation.attachments

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickDescription
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.domain.EmbedFinder
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.view.EditorContent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A note's attachments on screen, rendered headless on the AWT event thread, in a 1200 × 900 px window at 1.5
 * density: in Edit mode each file shows in place of its line while the cursor is in another block, and its chip
 * opens it; in Preview a missing file offers Locate…; Mod+V and More › Image or file ask the editor to attach.
 */
class EditorAttachmentsScreenTest {
    @Test
    fun `in edit mode the chip of a file away from the cursor opens it, mod+v pastes and more picks a file`() {
        val intents = render { scene ->
            scene.clickText(MENU_CHIP) { settle(scene) }
            scene.clickText("The plate:") { settle(scene) }
            scene.sendKeyEvent(ctrlV())
            scene.clickDescription("More") { settle(scene) }
            scene.clickText("Image or file") { settle(scene) }
        }

        assertEquals(
            listOf(
                EditorIntent.OnAttachmentOpen(MENU),
                EditorIntent.OnPaste,
                EditorIntent.OnAttachmentPick
            ),
            intents.filterNot { it == EditorIntent.OnFocusLost }
        )
    }

    @Test
    fun `in preview the chip opens the file and a missing one offers locate`() {
        val intents = render { scene ->
            scene.clickText(MENU_CHIP) { settle(scene) }
            scene.clickText("Locate…") { settle(scene) }
        }

        assertEquals(
            listOf(
                EditorIntent.OnAttachmentOpen(MENU),
                EditorIntent.OnAttachmentLocate(EmbedFinder().embeds(text = TEXT)[2])
            ),
            intents
        )
    }

    private fun render(actions: (ImageComposeScene) -> Unit): List<EditorIntent> {
        val intents = mutableListOf<EditorIntent>()

        UiThread.run {
            ImageComposeScene(
                width = WINDOW_WIDTH,
                height = WINDOW_HEIGHT,
                density = Density(DENSITY)
            ) {
                NotekeaTheme(false) {
                    EditorContent(
                        EditorState(NOTE, attachments = views()),
                        TextFieldState(
                            TEXT,
                            TextRange(0)
                        ),
                        PreviewPlatformConventions.linux,
                        { intents += it }
                    )
                }
            }.use { scene ->
                settle(scene)
                actions(scene)
            }
        }

        return intents
    }

    private fun views(): List<AttachmentView> {
        val embeds = EmbedFinder().embeds(TEXT)

        val picture = ImageBitmap(width = IMAGE_WIDTH, height = IMAGE_HEIGHT).also {
            Canvas(image = it).drawRect(
                Rect(0f, 0f, 600f, 300f),
                Paint()
            )
        }

        return listOf(
            AttachmentView(
                embeds[0],
                AttachmentKind.IMAGE,
                RelativePath(PLATE),
                picture
            ),
            AttachmentView(
                embeds[1],
                AttachmentKind.OTHER,
                MENU
            ),
            AttachmentView(
                embeds[2],
                AttachmentKind.IMAGE,
                null
            )
        )
    }

    private var frame = 0L

    private fun settle(scene: ImageComposeScene) {
        repeat(SETTLE_FRAMES) {
            frame += FRAME_NANOS
            scene.render(frame)
            Thread.sleep(PARSE_PAUSE_MILLIS)
        }
    }

    @OptIn(InternalComposeUiApi::class)
    private fun ctrlV(): KeyEvent = KeyEvent(
        Key.V,
        KeyEventType.KeyDown,
        isCtrlPressed = true
    )

    companion object {
        private const val DENSITY = 1.5f
        private const val FRAME_NANOS = 160_000_000L
        private const val IMAGE_HEIGHT = 300
        private const val IMAGE_WIDTH = 600
        private const val MENU_CHIP = "menu.pdf"
        private const val PARSE_PAUSE_MILLIS = 30L
        private const val PLATE = "attachments/plate.png"
        private const val SETTLE_FRAMES = 6
        private const val TEXT =
            "# Arepas\n\nThe plate:\n![[plate.png|300]]\nThe menu:\n![[menu.pdf]]\n![[gone.png]]\nEnd.\n"
        private const val WINDOW_HEIGHT = 900
        private const val WINDOW_WIDTH = 1200
        private val MENU = RelativePath("Recipes/menu.pdf")
        private val NOTE = RelativePath("Recipes/Arepas.md")
    }
}
