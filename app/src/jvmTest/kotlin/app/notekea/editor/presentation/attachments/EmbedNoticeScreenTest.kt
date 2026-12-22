package app.notekea.editor.presentation.attachments

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.texts
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.EmbedKind
import app.notekea.editor.domain.EmbedProblem
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.reading.ReadLink
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Embedded notes inside each other and the notes that cannot be shown, rendered headless: a nested note's frame and a
 * picture show inside their parent's, each notice says why in plain words, Create note asks for the missing note as a
 * link to it does, and Open note opens the note.
 */
class EmbedNoticeScreenTest {
    @Test
    fun `a nested note shows inside its frame, notices explain themselves, and their buttons create or open notes`() {
        val intents = mutableListOf<EditorIntent>()
        var texts = emptyList<String>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    Column {
                        listOf(nested, missing, noHeading, circular).forEach {
                            AttachmentBlock(
                                it,
                                { intent -> intents += intent }
                            )
                        }
                    }
                }
            }.use { scene ->
                scene.render(0L)
                texts = scene.texts()
                scene.clickText(CREATE) { scene.render(0L) }

                // The frames' titles say Open note too; the missing heading's button is the last one.
                scene.clickText(
                    OPEN_NOTE,
                    OPEN_NOTE_BUTTON
                ) { scene.render(0L) }
            }
        }

        assertEquals(
            listOf(
                "Pantry",
                "Shelf",
                "This note does not exist yet.",
                "Arepas has no heading “Dessert”.",
                "Circular embed: this note is already shown above, so it stops here."
            ),
            texts
                .filter {
                    it in EXPECTED_TEXTS
                }.distinct()
        )

        assertEquals(
            listOf<EditorIntent>(
                EditorIntent.OnLinkClick(
                    ReadLink.Note("Weekend menu", LinkKind.WIKI)
                ),
                EditorIntent.OnLinkClick(
                    ReadLink.Note("Recipes/Arepas", LinkKind.WIKI)
                )
            ),
            intents
        )
    }

    private val nested = note(
        "Pantry",
        "Pantry.md",
        "Corn flour\n![[plate.png]]\n![[Shelf]]",
        nested = listOf(
            AttachmentView(
                Embed(
                    11..24,
                    "plate.png",
                    EmbedKind.WIKI,
                    true
                ),
                AttachmentKind.IMAGE,
                RelativePath("attachments/plate.png"),
                ImageBitmap(PLATE_WIDTH, PLATE_HEIGHT)
            ),
            note(
                "Shelf",
                "Shelf.md",
                "Top shelf",
                range = 26..35
            )
        )
    )
    private val missing = note(
        "Weekend menu",
        null,
        problem = EmbedProblem.MISSING_NOTE
    )
    private val noHeading = note(
        "Arepas#Dessert",
        "Recipes/Arepas.md",
        problem = EmbedProblem.MISSING_SECTION
    )
    private val circular = note(
        "Pantry",
        "Pantry.md",
        problem = EmbedProblem.CIRCULAR
    )

    private fun note(
        target: String,
        path: String?,
        text: String? = null,
        problem: EmbedProblem? = null,
        nested: List<AttachmentView> = emptyList(),
        range: IntRange = 0..0
    ) = AttachmentView(
        Embed(
            range,
            target,
            EmbedKind.WIKI,
            true,
            isNote = true
        ),
        AttachmentKind.NOTE,
        path?.let { RelativePath(it) },
        noteText = text,
        nested = nested,
        problem = problem
    )

    companion object {
        private const val CREATE = "Create note"
        private const val HEIGHT = 1000
        private const val OPEN_NOTE = "Open note"
        private const val PLATE_HEIGHT = 20
        private const val PLATE_WIDTH = 40
        private const val OPEN_NOTE_BUTTON = 2
        private const val WIDTH = 800
        private val EXPECTED_TEXTS = setOf(
            "Pantry",
            "Shelf",
            "This note does not exist yet.",
            "Arepas has no heading “Dessert”.",
            "Circular embed: this note is already shown above, so it stops here."
        )
    }
}
