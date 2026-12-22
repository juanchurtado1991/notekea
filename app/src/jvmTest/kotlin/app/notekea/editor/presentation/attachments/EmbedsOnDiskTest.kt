package app.notekea.editor.presentation.attachments

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.notes.data.OkioAttachmentStore
import app.notekea.core.notes.data.OkioNoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.data.JvmLocalTimeFormatter
import app.notekea.editor.domain.AttachFileUseCase
import app.notekea.editor.domain.EmbedProblem
import app.notekea.editor.domain.FakeYouTubeDetails
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import java.nio.file.Files
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/**
 * Embedded notes on real files: a temporary vault whose notes embed each other in a chain, around
 * in a circle, by a block and towards a note that is not there, read by the real adapters.
 */
@OptIn(ExperimentalPathApi::class)
class EmbedsOnDiskTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val vault = Files.createTempDirectory(TEMP_PREFIX)
    private val store = OkioAttachmentStore(
        FileSystem.SYSTEM,
        dispatchers
    )
    private val settings = ObsidianVaultSettingsReader(
        FileSystem.SYSTEM,
        dispatchers
    )

    @AfterTest
    fun deleteVault() {
        vault.deleteRecursively()
    }

    @Test
    fun `a chain of embedded notes, a circle, a block and a missing note are shown as they are on disk`() =
        runTest(testDispatcher) {
            mapOf(
                "Recipes/Arepas.md" to "Dough first ^dough\n\n![[Pantry]]",
                "Pantry.md" to "---\ntags: [home]\n---\nCorn flour\n![[Kitchen/Shelf]]",
                "Kitchen/Shelf.md" to "Top shelf\n![[Pantry]]"
            ).forEach { (name, text) ->
                vault
                    .resolve(name)
                    .also { Files.createDirectories(it.parent) }
                    .let { Files.writeString(it, text) }
            }

            val views = attachments().viewsOf(
                RelativePath("Menu.md"),
                "![[Arepas#^dough]]\n![[Arepas]]\n![[Weekend menu]]\n"
            )

            val pantry = views[1].nested.single()
            val shelf = pantry.nested.single()

            assertEquals(
                listOf(
                    Triple("Arepas#^dough", "Dough first", null),
                    Triple("Arepas", "Dough first ^dough\n\n![[Pantry]]", null),
                    Triple("Weekend menu", null, EmbedProblem.MISSING_NOTE),
                    Triple("Pantry", "Corn flour\n![[Kitchen/Shelf]]", null),
                    Triple("Kitchen/Shelf", "Top shelf\n![[Pantry]]", null),
                    Triple("Pantry", null, EmbedProblem.CIRCULAR)
                ),
                (views + pantry + shelf + shelf.nested).map {
                    Triple(it.embed.target, it.noteText, it.problem)
                }
            )
        }

    @Test
    fun `an embedded note that is not UTF-8 says so, and never shows as replaced characters`() =
        runTest(testDispatcher) {
            Files.write(vault.resolve("Latin.md"), byteArrayOf(0x41, 0xE9.toByte()))

            val view = attachments()
                .viewsOf(
                    RelativePath("Menu.md"),
                    "![[Latin]]\n"
                ).single()

            assertEquals(
                EmbedProblem.UNREADABLE_NOTE to null,
                view.problem to view.noteText
            )
        }

    private fun attachments() = EditorAttachments(
        vault.toString(),
        store,
        settings,
        AttachFileUseCase(
            store,
            settings,
            OkioNoteFileOperations(
                FileSystem.SYSTEM,
                dispatchers
            ),
            JvmLocalTimeFormatter(),
            Clock.System
        ),
        FakeYouTubeDetails(),
        dispatchers
    )

    companion object {
        private const val TEMP_PREFIX = "notekea-embeds"
    }
}
