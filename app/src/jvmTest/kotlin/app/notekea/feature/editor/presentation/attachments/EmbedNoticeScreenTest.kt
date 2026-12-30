package app.notekea.feature.editor.presentation.attachments

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.clickText
import app.notekea.core.ui.texts
import app.notekea.feature.editor.domain.embeds.Embed
import app.notekea.feature.editor.domain.embeds.EmbedKind
import app.notekea.feature.editor.domain.embeds.EmbedProblem
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.reading.ReadLink
import kotlin.test.Test
import kotlin.test.assertEquals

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
                            AttachmentBlock(it, { intent -> intents += intent })
                        }
                    }
                }
            }.use { scene ->
                scene.render(0L)
                texts = scene.texts()
                scene.clickText(CREATE) { scene.render(0L) }

                scene.clickText(OPEN_NOTE, OPEN_NOTE_BUTTON) { scene.render(0L) }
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
                EditorIntent.OnLinkClick(ReadLink.Note("Weekend menu", LinkKind.WIKI)),
                EditorIntent.OnLinkClick(ReadLink.Note("Recipes/Arepas", LinkKind.WIKI))
            ),
            intents
        )
    }

    private val nested = AttachmentView.Note(
        embed("Pantry"),
        RelativePath("Pantry.md"),
        "Corn flour\n![[plate.png]]\n![[Shelf]]",
        listOf(
            AttachmentView.File(
                embed("plate.png", 11..24),
                RelativePath("attachments/plate.png"),
                ImageBitmap(PLATE_WIDTH, PLATE_HEIGHT)
            ),
            AttachmentView.Note(
                embed("Shelf", 26..35),
                RelativePath("Shelf.md"),
                "Top shelf"
            )
        )
    )
    private val missing = AttachmentView.Notice(embed("Weekend menu"), EmbedProblem.MISSING_NOTE)
    private val noHeading = AttachmentView.Notice(
        embed("Arepas#Dessert"),
        EmbedProblem.MISSING_SECTION,
        RelativePath("Recipes/Arepas.md")
    )
    private val circular = AttachmentView.Notice(
        embed("Pantry"),
        EmbedProblem.CIRCULAR,
        RelativePath("Pantry.md")
    )

    private fun embed(target: String, range: IntRange = 0..0) = Embed(
        range,
        target,
        EmbedKind.WIKI,
        true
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
