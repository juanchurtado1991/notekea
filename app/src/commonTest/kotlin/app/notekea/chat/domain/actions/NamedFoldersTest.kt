package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The one rule of which folder a name means, whatever tool asks. */
class NamedFoldersTest {
    private val folders = listOf("Web", "Archive/Web", "Projects/Mobile", "Work/Projects/Mobile", "Work/Notes", "work")
        .map { RelativePath(it) }

    private fun named(name: String): List<String> = NamedFolders.of(name, folders).map { it.value }

    @Test
    fun `the folder at the whole path comes first, else those whose path ends with the names, whole names only`() {
        assertEquals(
            listOf(
                listOf("Web"),
                listOf("Projects/Mobile"),
                listOf("Projects/Mobile", "Work/Projects/Mobile"),
                listOf("Work/Notes"),
                emptyList(),
                emptyList()
            ),
            listOf(
                named("web"),
                named("/Projects/Mobile/"),
                named("mobile"),
                named("notes"),
                named("tes"),
                named(" / ")
            )
        )
    }

    @Test
    fun `two folders whose names differ in case alone are told apart by it`() {
        val twins = listOf(RelativePath("Web"), RelativePath("web"))

        assertEquals(
            listOf(1, 1, 2),
            listOf("Web", "web", "WEB").map { NamedFolders.of(it, twins).size }
        )
    }
}
