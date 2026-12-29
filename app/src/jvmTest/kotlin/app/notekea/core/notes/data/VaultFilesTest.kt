package app.notekea.core.notes.data

import app.notekea.clips.domain.Article
import app.notekea.clips.domain.SectionStep
import app.notekea.clips.domain.WebClip
import app.notekea.clips.domain.WebClipWriter
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.CreateNotes
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.freePathOf
import app.notekea.templates.domain.CreateTemplatesFolderUseCase
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Folders Notekea makes are named in lowercase, and a vault's own folder of that name in another case ("Journal") is
 * the one used: a note is read and written in it, never in a second folder beside it.
 */
class VaultFilesTest : VaultOnDiskTestBase() {
    private val locks = NoteLocks()
    private val operations = OkioNoteFileOperations(
        FileSystem.SYSTEM,
        dispatchers,
        locks
    )

    private val store = OkioNoteContentStore(
        FileSystem.SYSTEM,
        dispatchers,
        NioNoteFileAttributes(),
        locks
    )

    @Test
    fun `a note in a vault's Journal is read and made there, asked for in lowercase`() = runTest(testDispatcher) {
        write("Journal/2026-12-13.md", "# Sat\n")
        write("Notekea/Memory.md", "## About me\n")

        val memory = store.read(
            vaultPath,
            operations.placeOf(vaultPath, RelativePath("notekea/Memory.md"))
        )

        operations.createFile(
            vaultPath,
            RelativePath("journal/2026-12-14.md")
        )

        assertEquals(
            listOf<Any?>(
                "## About me\n",
                listOf("Journal", "Notekea"),
                listOf("2026-12-13.md", "2026-12-14.md")
            ),
            listOf(
                memory,
                vault.listDirectoryEntries().map { it.name }.sorted(),
                vault
                    .resolve("Journal")
                    .listDirectoryEntries()
                    .map { it.name }
                    .sorted()
            )
        )
    }

    @Test
    fun `what is made in a folder named in another case answers the path the vault lists it by`() =
        runTest(testDispatcher) {
            listOf("Journal/Trips", "Charts", "Templates", "Web Sources").forEach {
                vault.resolve(it).createDirectories()
            }

            val note =
                CreateNotes.withoutProperties(operations, store)(vaultPath, RelativePath("journal/trips"), "Lima")
            val chart = freePathOf(operations, vaultPath, RelativePath("charts"), "Flow", ".canvas")
            val settings = ObsidianVaultSettingsReader(FileSystem.SYSTEM, dispatchers)

            val template = CreateTemplatesFolderUseCase(settings, operations, store)(vaultPath, "Day", "# Day\n")

            assertEquals(
                listOf<Any?>("Journal/Trips/Lima.md", "Charts/Flow.canvas", "Templates/Day.md"),
                listOf(note.valueOrNull()?.value, chart.value, template.valueOrNull()?.value)
            )
        }

    @Test
    fun `a clipped section goes to the folder of web sources the vault has`() = runTest(testDispatcher) {
        vault.resolve("Web Sources").createDirectories()
        val docs = WebClip("https://x.com/docs", "Docs", "", Article("Docs", listOf("What it is.")))
        val setup = WebClip("https://x.com/docs/setup", "Setup", "", Article("Setup", listOf("How to start.")))
        val section = SectionStep.Done(docs, listOf(setup), emptyList())

        val index = WebClipWriter(operations, store).section(vaultPath, section, "2026-11-11", 1)

        assertEquals(
            listOf<Any?>("Web Sources/Docs.md", listOf("Docs.md", "docs"), listOf("Setup.md"), true),
            listOf(
                index?.value,
                vault
                    .resolve("Web Sources")
                    .listDirectoryEntries()
                    .map { it.name }
                    .sorted(),
                vault.resolve("Web Sources/docs").listDirectoryEntries().map { it.name },
                index?.let { store.read(vaultPath, it) }.orEmpty().contains("[[docs/Setup|Setup]]")
            )
        )
    }

    @Test
    fun `a note is found whichever way its accents are written, and not made twice`() = runTest(testDispatcher) {
        write("Cafe\u0301.md", "Black.\n")

        val read = store.read(vaultPath, operations.placeOf(vaultPath, RelativePath("Caf\u00E9.md")))
        val made = operations.createFile(vaultPath, RelativePath("Caf\u00E9.md"))

        assertEquals(
            listOf<Any?>("Black.\n", Outcome.Failure(NotesError.NameTaken("Caf\u00E9.md")), 1),
            listOf(read, made, vault.listDirectoryEntries().size)
        )
    }

    private fun write(path: String, text: String) {
        val file: Path = vault.resolve(path)
        file.parent.createDirectories()
        file.writeText(text)
    }
}
