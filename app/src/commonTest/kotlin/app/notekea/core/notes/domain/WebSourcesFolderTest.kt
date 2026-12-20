package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class WebSourcesFolderTest {
    @Test
    fun `a clip's own text starts at its heading alone, where a line opens`() {
        val bodies = listOf(
            "Notes\n### Original text\n## Original text of the law\n## Original text  \nPage",
            "Notes\r\n## Original text\r\nPage",
            "Notes\n> ## Original text\n   ## Original text\nPage",
            "## Original text ##\nPage",
            "##\tOriginal text\nPage",
            "##   Original text\nPage"
        )

        val starts = bodies.map { WebSourcesFolder.originalStartIn(body = it) }

        assertEquals(
            expected = listOf(52, 7, null, 0, 0, 0),
            actual = starts
        )
    }
}
