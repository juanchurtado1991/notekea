package app.notekea.core.notes.domain.text

import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class NoteTextCacheTest {
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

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

    @Test
    fun `asking for some notes keeps the rest, and only a note gone from the vault is dropped`() = runTest {
        val home = entry("Home.md")
        val plan = entry("Plan.md")
        val both = listOf(home, plan)
        both.forEach { store.texts[it.file.path] = "Text" }

        cache.textsOf(VAULT, both)
        cache.textsOf(VAULT, listOf(plan))
        cache.keepOnly(VAULT, setOf(home.file.path))
        cache.textsOf(VAULT, both)

        assertEquals(listOf(home, plan, plan).map { it.file.path }, store.reads)
    }

    @Test
    fun `a closed vault leaves nothing held, not even what was being read as it closed`() = runTest {
        val home = entry("Home.md")
        store.texts[home.file.path] = "Home"
        val gate = CompletableDeferred<Unit>()
        store.readGate = gate

        val reading = launch { cache.textsOf(VAULT, listOf(home)) }
        runCurrent()
        cache.close(VAULT)
        gate.complete(Unit)
        reading.join()
        cache.textsOf(VAULT, listOf(home))

        assertEquals(List(2) { home.file.path }, store.reads)
    }
}
