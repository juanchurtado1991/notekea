package app.notekea.tree.domain

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.NioNoteFileAttributes
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.notes.data.OkioNoteContentStore
import app.notekea.core.notes.data.OkioNoteFileOperations
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Folders are named in lowercase (the developer's smoke of 2026-12-14): the ones an older Notekea made are renamed
 * when a vault opens, the links following, and until then the files are found in them whatever the case.
 */
@OptIn(ExperimentalPathApi::class)
class LowercaseAppFoldersTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher = testDispatcher)
    private val vault = Files.createTempDirectory(TEMP_PREFIX)
    private val operations = OkioNoteFileOperations(
        fileSystem = FileSystem.SYSTEM,
        dispatchers = dispatchers
    )

    private val store = OkioNoteContentStore(
        fileSystem = FileSystem.SYSTEM,
        dispatchers = dispatchers,
        attributes = NioNoteFileAttributes()
    )

    private val lowercase = LowercaseAppFoldersUseCase(
        noteScanner = OkioNoteScanner(fileSystem = FileSystem.SYSTEM, dispatchers = dispatchers),
        vaultSettings = ObsidianVaultSettingsReader(
            fileSystem = FileSystem.SYSTEM,
            dispatchers = dispatchers
        ),
        renameEntry = RenameEntryUseCase(
            noteFileOperations = operations,
            validateFileName = ValidateFileNameUseCase()
        ),
        updateLinksAfterRename = UpdateLinksAfterRenameUseCase(
            planLinkUpdates = PlanLinkUpdatesUseCase(
                noteContentStore = store,
                linkFinder = JetBrainsMarkdownLinkFinder()
            ),
            applyLinkUpdates = ApplyLinkUpdatesUseCase(noteContentStore = store)
        )
    )

    @AfterTest
    fun deleteVault() {
        vault.deleteRecursively()
    }

    @Test
    fun `the folders an older Notekea made are renamed in lowercase, the links to their notes following`() =
        runTest(context = testDispatcher) {
            write(path = "Journal/2026-12-13.md", text = "# Sat\n")
            write(path = "Templates/Meeting.md", text = "# Meeting\n")
            write(path = "Notekea/Memory.md", text = "## About me\n")
            write(path = "Projects/Plan.md", text = "See [[Journal/2026-12-13]].\n")

            val renamed = lowercase(vaultPath = vault.toString())

            assertEquals(
                expected = listOf<Any?>(
                    listOf("Journal" to "journal", "Templates" to "templates", "Notekea" to "notekea"),
                    listOf("Projects", "journal", "notekea", "templates"),
                    "See [[journal/2026-12-13]].\n"
                ),
                actual = listOf(
                    renamed.map { (from, to) ->
                        from.value to to.value
                    },
                    vault.listDirectoryEntries().map { it.name }.sorted(),
                    vault.resolve("Projects/Plan.md").readText()
                )
            )
        }

    @Test
    fun `a folder Obsidian's settings name is the person's, and is found whatever the case`() =
        runTest(context = testDispatcher) {
            write(path = ".obsidian/daily-notes.json", text = """{"folder":"Journal"}""")
            write(path = "Journal/2026-12-13.md", text = "# Sat\n")
            write(path = "Notekea/Memory.md", text = "## About me\n")

            val beforeRename = store.read(
                vaultPath = vault.toString(),
                path = RelativePath(value = "notekea/Memory.md")
            )

            val renamed = lowercase(vaultPath = vault.toString())

            assertEquals(
                expected = listOf<Any?>("## About me\n", listOf("Notekea" to "notekea"), true),
                actual = listOf(
                    beforeRename,
                    renamed.map { (from, to) ->
                        from.value to to.value
                    },
                    Files.isDirectory(vault.resolve("Journal"))
                )
            )
        }

    private fun write(path: String, text: String) {
        val file: Path = vault.resolve(path)
        file.parent.createDirectories()
        file.writeText(text = text)
    }

    private companion object {
        const val TEMP_PREFIX = "notekea-lowercase"
    }
}
