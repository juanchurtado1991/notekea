package app.notekea.feature.chat.data

import app.notekea.feature.query.data.GhostQueryJsonReader
import kotlin.test.Test
import kotlin.test.assertEquals

class GhostTextNotesReaderTest {
    private val reader = GhostTextNotesReader()
    private val queries = GhostQueryJsonReader()

    @Test
    fun `a reply that is not the JSON asked for is read as none`() {
        val broken = listOf(
            "{\"notes\":[{\"title\":\"Groceries\",\"text\":\"Half of it",
            "Sure! Here are the notes.",
            ""
        )

        assertEquals(
            broken.map { listOf(null, null) },
            broken.map {
                listOf(reader.readNotes(it), queries.read(it))
            }
        )
    }

    @Test
    fun `the notes as asked are read, one without a text left out`() {
        assertEquals(
            listOf("Groceries" to "Milk and eggs."),
            reader.readNotes(
                "{\"notes\":[{\"title\":\" Groceries \",\"text\":\"Milk and eggs.\"}," +
                    "{\"title\":\"Empty\",\"text\":\" \"}]}"
            )
        )
    }
}
