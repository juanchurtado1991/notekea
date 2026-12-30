package app.notekea.feature.editor.data

import com.ghost.serialization.Ghost
import kotlin.test.Test
import kotlin.test.assertEquals

class OEmbedTest {
    @Test
    fun `the title and the picture's address are read with their escapes undone, the other fields left`() {
        val json = """{"title":"Cómo hacer \"arepas\"","author_name":"Ana","height":113,""" +
            """"thumbnail_url":"https:\/\/i.ytimg.com\/vi\/dQw4w9WgXcQ\/hqdefault.jpg","provider_name":"YouTube"}"""

        assertEquals(
            OEmbed("Cómo hacer \"arepas\"", "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg"),
            Ghost.deserialize<OEmbed>(json)
        )
    }

    @Test
    fun `an answer with neither is read as having none`() {
        assertEquals(OEmbed(), Ghost.deserialize<OEmbed>("""{"provider_name":"YouTube"}"""))
    }
}
