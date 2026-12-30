package app.notekea.autotest

import app.notekea.core.common.files.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking

/** The app opens things on its own threads while a case, on the test's, looks at what was opened. */
class RecordingsTest {
    @Test
    fun `what is opened while a case looks does not fail the look`() {
        val links = RecordingLinkOpener()
        val files = RecordingFileOpener()
        val shown = RecordingFileRevealer()

        val looks = listOf(
            links.opened.lookedAtWhile { links.open(ADDRESS) },
            files.opened.lookedAtWhile { files.open(VAULT, FILE) },
            shown.revealed.lookedAtWhile { shown.reveal(VAULT, FILE) }
        )

        assertEquals(List(3) { 1 }, looks)
        assertEquals(listOf(ADDRESS, ADDRESS), links.opened)
    }

    private fun List<Any>.lookedAtWhile(open: suspend () -> Unit): Int {
        runBlocking { open() }
        return map { runBlocking { open() } }.size
    }

    private companion object {
        const val ADDRESS = "https://example.com"
        const val VAULT = "/vault"
        val FILE = RelativePath("file.sh")
    }
}
