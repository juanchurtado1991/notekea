package app.notekea.editor.presentation.attachments

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.EmbedProblem
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The embeds smoke cases on the smoke data: `Editor/Embeds/Embeds practice` read in a vault laid out as `smoke.sh
 * prepare` lays out the Playground Vault.
 */
@OptIn(ExperimentalPathApi::class)
class SmokeEmbedsTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val vault = Files.createTempDirectory(TEMP_PREFIX)

    @AfterTest
    fun deleteVault() {
        vault.deleteRecursively()
    }

    @Test
    fun `1_15-01 the practice note's embeds show or say why, as the guide lists them`() = runTest(testDispatcher) {
        assertEquals(
            listOf(
                "Pantry" to null,
                "Loop A" to null,
                "Embeds practice" to EmbedProblem.CIRCULAR,
                "Shopping basics#Dairy" to null,
                "Shopping basics#Dessert" to EmbedProblem.MISSING_SECTION,
                "Blocks#^dough" to null,
                "Blocks#^corn" to null,
                "Blocks#^prices" to null,
                "Blocks#^nothing" to EmbedProblem.MISSING_SECTION,
                "Weekend menu" to EmbedProblem.MISSING_NOTE
            ),
            practiceViews().filter { it.embed.isOwnLine }.map {
                it.embed.target to (it as? AttachmentView.Notice)?.problem
            }
        )
    }

    @Test
    fun `1_15-02 the chain nests three notes deep with the plate, and the loop stops where it comes back`() =
        runTest(testDispatcher) {
            val views = practiceViews()
            val pantry = views.first() as AttachmentView.Note
            val shelf = pantry.nested.last() as AttachmentView.Note
            val bin = shelf.nested.single() as AttachmentView.Note
            val loop = (views[1] as AttachmentView.Note).nested.single() as AttachmentView.Note

            assertEquals(
                AttachmentKind.IMAGE,
                (pantry.nested.first() as AttachmentView.File).kind
            )

            assertEquals(
                listOf(EmbedProblem.TOO_DEEP, EmbedProblem.CIRCULAR),
                listOf(bin, loop).map {
                    (it.nested.single() as AttachmentView.Notice).problem
                }
            )
        }

    @Test
    fun `1_15-03 the blocks show a paragraph, a list item and a table without their markers`() =
        runTest(testDispatcher) {
            assertEquals(
                listOf(
                    "Soak the corn flour for ten minutes,\nthen shape the dough into discs.",
                    "- Buy fresh corn",
                    "| Item | Price |\n|---|---|\n| Flour | 3 |\n| Cheese | 5 |"
                ),
                practiceViews()
                    .filter { it.embed.target.startsWith("Blocks#^") }
                    .mapNotNull { (it as? AttachmentView.Note)?.text }
            )
        }

    /** The embeds of the practice note, in a vault laid out as `prepare` lays out the Playground Vault. */
    private suspend fun practiceViews(): List<AttachmentView> {
        File(SMOKE_EMBEDS).copyRecursively(vault.resolve("Editor/Embeds").toFile())
        File(SHOPPING_NOTE).copyTo(vault.resolve("Editor/Shopping basics.md").toFile())
        File(SMOKE_ATTACHMENTS).copyRecursively(vault.resolve("attachments").toFile())
        val text = File(SMOKE_EMBEDS, PRACTICE.name).readText()
        return onDiskAttachments(vault, dispatchers).viewsOf(PRACTICE, text)
    }

    companion object {
        private const val SHOPPING_NOTE = "../smoke-data/notes/Shopping basics.md"
        private const val SMOKE_ATTACHMENTS = "../smoke-data/attachments"
        private const val SMOKE_EMBEDS = "../smoke-data/notes/embeds"
        private const val TEMP_PREFIX = "notekea-smoke-embeds"
        private val PRACTICE = RelativePath("Editor/Embeds/Embeds practice.md")
    }
}
