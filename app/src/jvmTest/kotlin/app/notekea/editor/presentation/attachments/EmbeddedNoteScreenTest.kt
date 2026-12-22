package app.notekea.editor.presentation.attachments

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.EmbedKind
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.reading.ReadLink
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A note embedded with `![[Note]]` shows its text in place, as in Obsidian; a click on its title opens the note.
 */
class EmbeddedNoteScreenTest {
    @Test
    fun `clicking an embedded note's title opens that note`() {
        val intents = mutableListOf<EditorIntent>()

        UiThread.run {
            ImageComposeScene(
                width = WINDOW_WIDTH,
                height = WINDOW_HEIGHT,
                density = Density(DENSITY)
            ) {
                NotekeaTheme(false) {
                    AttachmentBlock(
                        AttachmentView(
                            Embed(
                                0..0,
                                TARGET,
                                EmbedKind.WIKI,
                                true
                            ),
                            AttachmentKind.NOTE,
                            PATH,
                            noteText = TEXT
                        ),
                        { intents += it }
                    )
                }
            }.use { scene ->
                scene.render(0L)
                scene.sendPointerEvent(PointerEventType.Press, TITLE)
                scene.sendPointerEvent(PointerEventType.Release, TITLE)
                scene.render(FRAME_NANOS)
            }
        }

        assertEquals(
            listOf<EditorIntent>(
                EditorIntent.OnLinkClick(
                    ReadLink.Note("Editor/Shopping basics", LinkKind.WIKI)
                )
            ),
            intents
        )
    }

    companion object {
        private const val DENSITY = 1f
        private const val FRAME_NANOS = 16_000_000L
        private const val TARGET = "Shopping basics#Dairy"
        private const val TEXT = "## Dairy\n\n- Fresh cheese"
        private const val WINDOW_HEIGHT = 300
        private const val WINDOW_WIDTH = 600
        private val PATH = RelativePath("Editor/Shopping basics.md")
        private val TITLE = Offset(60f, 21f)
    }
}
