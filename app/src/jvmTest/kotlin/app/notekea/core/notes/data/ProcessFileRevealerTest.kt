package app.notekea.core.notes.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.data.runCommand
import app.notekea.core.platform.domain.OperatingSystem
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class ProcessFileRevealerTest {
    private val commands = mutableListOf<List<String>>()
    private val vault: Path = Files.createTempDirectory(TEMP_PREFIX).also { root ->
        listOf(NOTE.value, LOOSE_NOTE).forEach { note ->
            root
                .resolve(note)
                .createParentDirectories()
                .writeText(CONTENT)
        }
    }

    @AfterTest
    fun deleteVault() {
        vault.deleteRecursively()
    }

    @Test
    fun `an entry that is gone is reported without opening anything, and so is a vault that moved`() = runBlocking {
        val linux = revealer(OperatingSystem.LINUX, emptyList())

        val missingNote = linux.reveal(
            vault.toString(),
            RelativePath("Gone.md")
        )

        val movedVault = linux.reveal(
            vault.resolve("Moved").toString(),
            NOTE
        )

        assertEquals(
            listOf(
                Outcome.Failure(NotesError.EntryMissing("Gone.md")),
                Outcome.Failure(
                    NotesError.VaultMissing(vault.resolve("Moved").toString())
                )
            ),
            listOf(missingNote, movedVault)
        )

        assertEquals(emptyList(), commands)
    }

    @Test
    fun `macOS selects the entry in Finder`() = runBlocking {
        val outcome = revealer(
            operatingSystem = OperatingSystem.MACOS,
            exitCodes = listOf(0)
        ).reveal(
            vault.toString(),
            NOTE
        )

        assertEquals(
            Outcome.Success(Unit),
            outcome
        )

        assertEquals(
            listOf(listOf("open", "-R", entry())),
            commands
        )
    }

    @Test
    fun `windows counts a started File Explorer as success whatever its exit code`() = runBlocking {
        val outcomes = listOf(1, null).map { exitCode ->
            revealer(
                operatingSystem = OperatingSystem.WINDOWS,
                exitCodes = listOf(exitCode)
            ).reveal(
                vault.toString(),
                NOTE
            )
        }

        assertEquals(
            listOf(
                Outcome.Success(Unit),
                Outcome.Failure(NotesError.RevealFailed(NOTE.value))
            ),
            outcomes
        )

        assertEquals(
            listOf("explorer.exe", "/select,${entry()}"),
            commands.first()
        )
    }

    @Test
    fun `linux asks the file manager over D-Bus with an escaped uri`() = runBlocking {
        val note = RelativePath(LOOSE_NOTE)

        revealer(operatingSystem = OperatingSystem.LINUX, exitCodes = listOf(0)).reveal(
            vault.toString(),
            note
        )

        assertEquals(
            "array:string:" + vault
                .resolve(note.value)
                .toUri()
                .toString()
                .replace(",", "%2C"),
            commands.single()[6]
        )

        assertEquals(
            listOf("dbus-send", "--session", "--dest=org.freedesktop.FileManager1"),
            commands.single().take(3)
        )
    }

    @Test
    fun `linux opens the folder when the file manager cannot select, and fails when nothing works`() = runBlocking {
        val opened = revealer(
            operatingSystem = OperatingSystem.LINUX,
            exitCodes = listOf(1, 0)
        ).reveal(
            vault.toString(),
            NOTE
        )

        val failed = revealer(
            operatingSystem = OperatingSystem.LINUX,
            exitCodes = listOf(null, 4)
        ).reveal(
            vault.toString(),
            NOTE
        )

        assertEquals(
            listOf(
                Outcome.Success(Unit),
                Outcome.Failure(NotesError.RevealFailed(NOTE.value))
            ),
            listOf(opened, failed)
        )

        assertEquals(
            listOf("xdg-open", vault.resolve("Recipes").toString()),
            commands[1]
        )
    }

    @Test
    fun `linux opens the folder when no file manager answers`() = runBlocking {
        // As the real dbus-send: it learns that nobody answers only when told to wait for the reply.
        val noFileManager = { command: List<String> ->
            commands += command
            if (command.first() == "dbus-send" && "--print-reply" in command) 1 else 0
        }

        ProcessFileRevealer(OperatingSystem.LINUX, noFileManager, JvmAppDispatchers()).reveal(vault.toString(), NOTE)

        assertEquals(listOf("dbus-send", "xdg-open"), commands.map { it.first() })
    }

    private fun entry(): String = vault.resolve(NOTE.value).toString()

    private fun revealer(
        operatingSystem: OperatingSystem,
        exitCodes: List<Int?>
    ): ProcessFileRevealer {
        val remaining = exitCodes.toMutableList()

        return ProcessFileRevealer(
            operatingSystem,
            { command ->
                commands += command
                remaining.removeFirst()
            },
            JvmAppDispatchers()
        )
    }

    companion object {
        private const val LOOSE_NOTE = "Ideas/Loose, unsorted.md"
        private const val TEMP_PREFIX = "notekea-reveal"
        private const val CONTENT = "# Note\n"
        private val NOTE = RelativePath("Recipes/Arepas.md")
    }
}
