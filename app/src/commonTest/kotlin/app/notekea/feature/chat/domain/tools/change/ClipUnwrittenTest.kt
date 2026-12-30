package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ClipUnwrittenTest {
    @Test
    fun `a clip of none of the addresses the task writes is told which they are, each time`() = runTest {
        val said = listOf("clip $PAGE and $OTHER", "clip $OTHER please").map { task ->
            val context = ToolContext(
                VAULT,
                listOf(entry("Projects/Trip to Lisbon.md")),
                TurnTask(task),
                null
            )

            suspend fun clipped(url: String): String = replyOf(ChangeTools.clip, context, "url" to url)

            listOf(
                clipped(READ).substringBefore("."),
                clipped(READ).substringBefore("."),
                clipped("$OTHER/").substringBefore(".")
            )
        }

        assertEquals(
            listOf(
                listOf("clip: not added", "clip: not added", "clip: added"),
                listOf("clip: added", "clip: added", "clip: added")
            ),
            said
        )
    }

    private companion object {
        const val PAGE = "https://www.skyscanner.es/rutas-aereas/mad/lis"
        const val OTHER = "https://www.seat61.com/Portugal"
        const val READ = "https://www.booking.com/lisbon"
    }
}
