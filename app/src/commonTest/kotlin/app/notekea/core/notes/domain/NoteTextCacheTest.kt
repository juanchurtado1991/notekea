package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class NoteTextCacheTest {
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    // Reading one note forgot every other, so notes read in turns were read from the disk each time.
    @Test
    fun `the body of one note keeps the others, and only a changed note is read again`() = runTest {
        val home = entry("Home.md")
        val plan = entry("Plan.md")
        store.texts[home.file.path] = "Home"
        store.texts[plan.file.path] = "Plan"

        cache.textsOf(VAULT, listOf(home, plan))

        val bodies = listOf(home, plan, home, entry("Plan.md", 1)).map { cache.bodyOf(VAULT, it) }

        assertEquals(listOf("Home", "Plan", "Home", "Plan"), bodies)
        assertEquals(listOf(home, plan, plan).map { it.file.path }, store.reads)
    }
}
