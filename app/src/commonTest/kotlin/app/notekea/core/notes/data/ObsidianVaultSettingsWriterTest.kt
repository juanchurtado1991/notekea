package app.notekea.core.notes.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals

/** A vault's `.obsidian` files are replaced whole or left as they were, nothing left beside. */
class ObsidianVaultSettingsWriterTest {
    private val testDispatcher = StandardTestDispatcher()
    private val disk = FakeFileSystem().apply {
        createDirectories(FOLDER)
        write(FOLDER / APP_FILE) { writeUtf8(ORIGINAL) }
    }

    // The code review of 2026-11-22: a refused move left `app.json.notekea-tmp` beside the file.
    @Test
    fun `a write that fails leaves the settings file as it was and no temporary file behind`() =
        runTest(testDispatcher) {
            val outcome = writer(fileSystem = disk.refusingMoves()).setAttachmentFolder(
                VAULT,
                "Files"
            )

            assertEquals(
                listOf(
                    Outcome.Failure(
                        NotesError.OperationFailed(".obsidian/app.json")
                    ),
                    ORIGINAL,
                    listOf(APP_FILE)
                ),
                listOf(
                    outcome,
                    disk.read(FOLDER / APP_FILE) { readUtf8() },
                    disk.list(dir = FOLDER).map { it.name }
                )
            )
        }

    // The code review of 2026-11-22: one refusal, as Windows gives while Obsidian reads, failed it.
    @Test
    fun `a move refused for a moment is tried again, and the field is set`() = runTest(testDispatcher) {
        val outcome = writer(fileSystem = disk.refusingMoves(2)).setAttachmentFolder(
            VAULT,
            "Files"
        )

        assertEquals(
            listOf(Outcome.Success(Unit), true, listOf(APP_FILE)),
            listOf(
                outcome,
                "\"Files\"" in disk.read(FOLDER / APP_FILE) { readUtf8() },
                disk.list(dir = FOLDER).map { it.name }
            )
        )
    }

    private fun writer(fileSystem: FileSystem) = ObsidianVaultSettingsWriter(
        fileSystem,
        FakeAppDispatchers(testDispatcher)
    )

    private companion object {
        const val APP_FILE = "app.json"
        const val ORIGINAL = "{\n  \"attachmentFolderPath\": \"Attachments\"\n}"
        const val VAULT = "/home/ana/Notes"
        val FOLDER = VAULT.toPath() / ".obsidian"
    }
}
