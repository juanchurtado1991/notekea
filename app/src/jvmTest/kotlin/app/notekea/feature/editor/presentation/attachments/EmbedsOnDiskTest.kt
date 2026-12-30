package app.notekea.feature.editor.presentation.attachments

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.editor.domain.embeds.EmbedProblem
import java.nio.file.Files
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalPathApi::class)
class EmbedsOnDiskTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val vault = Files.createTempDirectory(TEMP_PREFIX)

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

            val views = onDiskAttachments(vault, dispatchers).viewsOf(
                RelativePath("Menu.md"),
                "![[Arepas#^dough]]\n![[Arepas]]\n![[Weekend menu]]\n"
            )

            val pantry = (views[1] as AttachmentView.Note).nested.single() as AttachmentView.Note
            val shelf = pantry.nested.single() as AttachmentView.Note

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
                    Triple(
                        it.embed.target,
                        (it as? AttachmentView.Note)?.text,
                        (it as? AttachmentView.Notice)?.problem
                    )
                }
            )
        }

    @Test
    fun `an embedded note that is not UTF-8 says so, and never shows as replaced characters`() =
        runTest(testDispatcher) {
            Files.write(vault.resolve("Latin.md"), byteArrayOf(0x41, 0xE9.toByte()))

            val view = onDiskAttachments(vault, dispatchers)
                .viewsOf(RelativePath("Menu.md"), "![[Latin]]\n")
                .single()

            assertEquals(EmbedProblem.UNREADABLE_NOTE, (view as AttachmentView.Notice).problem)
        }

    companion object {
        private const val TEMP_PREFIX = "notekea-embeds"
    }
}
