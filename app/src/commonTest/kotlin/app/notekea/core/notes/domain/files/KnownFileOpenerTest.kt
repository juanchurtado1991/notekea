package app.notekea.core.notes.domain.files

import app.notekea.core.common.files.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class KnownFileOpenerTest {
    private val system = FakeFileOpener()
    private val revealer = FakeFileRevealer()

    @Test
    fun `a file opens with its app only when its type is known, and any other is shown in its folder`() = runTest {
        val known = listOf("A.md", "a/Plate.PNG", "song.mp3", "Clip.mov", "Menu.pdf", "List.xlsx", "Flow.canvas")
        val unknown =
            listOf("tools/setup.exe", "run.sh", "App.desktop", "Tool.app", "menu.pdf.bat", "setup.exe.", "run")

        (known + unknown).forEach { KnownFileOpener(system, revealer).open("vault", RelativePath(it)) }

        assertEquals(known to unknown, system.opened.map { it.value } to revealer.revealed.map { it.value })
    }
}
