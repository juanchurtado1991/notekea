package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 web 4 (the 12B at 4 bits, batch 18n): "si, guárdalo" under flight prices clipped the page read, an address
 * the task does not write, and the card failed with none. Such a clip is sent to write_note.
 */
class ClipUnwrittenTest {
    @Test
    fun `a clip of an address the task does not write goes to write_note`() = runTest {
        val said = listOf("si, guárdalo", "clip $PAGE please", "clip $PAGE/ please").map { task ->
            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf(entry(path = "Projects/Trip to Lisbon.md")),
                task = task,
                openNote = null
            )

            val call = ToolCall(
                name = ChangeTools.clip.name,
                arguments = mapOf("url" to PAGE)
            )

            "write_note" in ChangeTools.clip.run(call = call, context = context).forModel
        }

        assertEquals(
            expected = listOf(true, false, false),
            actual = said
        )
    }

    private companion object {
        const val PAGE =
            "https://www.skyscanner.es/rutas-aereas/mad/lis/madrid-barajas-a-lisboa.html"
    }
}
