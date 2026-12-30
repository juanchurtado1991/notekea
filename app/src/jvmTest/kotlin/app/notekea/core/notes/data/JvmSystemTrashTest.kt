package app.notekea.core.notes.data

import app.notekea.core.platform.domain.OperatingSystem
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class JvmSystemTrashTest {
    @Test
    fun `linux trashes with gio and only a zero exit code counts`() {
        val commands = mutableListOf<List<String>>()
        val exitCodes = mutableListOf(0, 1, null)

        val trash = JvmSystemTrash(
            OperatingSystem.LINUX,
            { command ->
                commands += command
                exitCodes.removeFirst()
            }
        )

        assertEquals(listOf(true, false, false), List(3) { trash.moveToTrash(NOTE) })

        assertEquals(listOf("gio", "trash", "--", NOTE), commands.first())
    }

    @Test
    fun `a note gone when gio does not answer in time is in the trash, one it refused is not`() {
        val note = File.createTempFile("Arepas", ".md")

        val answers = listOf(null, 1).map { answer ->
            note.writeText("Arepas")

            val trash = JvmSystemTrash(
                OperatingSystem.LINUX,
                {
                    note.delete()
                    answer
                }
            )

            trash.moveToTrash(note.path)
        }

        assertEquals(listOf(true, false), answers)
    }

    companion object {
        private const val NOTE = "/home/ana/Notes/-dash.md"
    }
}
