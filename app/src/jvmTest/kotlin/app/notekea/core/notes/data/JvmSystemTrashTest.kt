package app.notekea.core.notes.data

import app.notekea.core.platform.data.runCommand
import app.notekea.core.platform.domain.OperatingSystem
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

        assertEquals(
            listOf(true, false, false),
            List(3) { trash.moveToTrash(NOTE) }
        )

        assertEquals(
            listOf("gio", "trash", "--", NOTE),
            commands.first()
        )
    }

    companion object {
        private const val NOTE = "/home/ana/Notes/-dash.md"
    }
}
