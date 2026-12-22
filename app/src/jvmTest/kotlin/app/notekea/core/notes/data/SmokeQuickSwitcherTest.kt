package app.notekea.core.notes.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FuzzyMatcher
import app.notekea.core.notes.domain.MarkdownLineStripper
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.search.domain.NoteMatchField
import app.notekea.search.domain.SearchNoteContentUseCase
import app.notekea.search.domain.SearchNotesUseCase
import app.notekea.tree.data.OkioNoteMetadataReader
import app.notekea.tree.domain.FakeFileWatcher
import app.notekea.tree.domain.FakeNoteMetadataCache
import app.notekea.tree.domain.ObserveVaultTreeUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The quick switcher cases of `MVP_SMOKE_TEST.md` (1.6) that can run headless, on the `Personal Notes` smoke vault
 * with the production scanner, frontmatter reader and content store: every result the smoke guide promises is checked
 * here against the real data, so the guide never states a value the vault does not hold.
 */
class SmokeQuickSwitcherTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val naturalNames = NaturalNameComparator()
    private val searchNotes = SearchNotesUseCase(
        FuzzyMatcher(),
        naturalNames
    )
    private val searchContent = SearchNoteContentUseCase(
        NoteTextCache(
            OkioNoteContentStore(
                FileSystem.SYSTEM,
                dispatchers,
                NioNoteFileAttributes()
            )
        ),
        naturalNames,
        MarkdownLineStripper(),
        dispatchers
    )

    @Test
    fun `1_6-01 typing are puts Arepas first, its first letters highlighted`() = runTest(
        testDispatcher
    ) {
        val first = searchNotes(loadNotes(), "are").first()

        assertEquals(
            Triple(AREPAS, NoteMatchField.NAME, listOf(0..2)),
            Triple(first.note.file.path.value, first.field, first.ranges)
        )
    }

    @Test
    fun `1_6-02 an alias finds its note and accents are ignored`() = runTest(
        testDispatcher
    ) {
        val notes = loadNotes()

        val alias = searchNotes(notes, "corn cakes").first()

        assertEquals(
            Triple(AREPAS, "Corn cakes", NoteMatchField.ALIAS),
            Triple(alias.note.file.path.value, alias.text, alias.field)
        )

        assertEquals(
            CAFE,
            searchNotes(notes, "cafe")
                .first()
                .note.file.path.value
        )
    }

    @Test
    fun `1_6-03 a search with a slash matches the path`() = runTest(testDispatcher) {
        val first = searchNotes(loadNotes(), "gard/tom").first()

        assertEquals(
            Triple(TOMATO_PLAN, NoteMatchField.PATH, "Projects/Garden/Tomato plan"),
            Triple(first.note.file.path.value, first.field, first.text)
        )
    }

    @Test
    fun `1_6-04 content search finds the word inside longer words, most matches first, lines as plain text`() = runTest(
        testDispatcher
    ) {
        val results = searchContent(VAULT, loadNotes(), "tomato")

        assertEquals(
            listOf(
                Triple(
                    JOURNAL_20,
                    2,
                    "Planted the last tomato seedlings; notes in Tomato plan. Cooked " +
                        "Arepas for dinner, the cheese ones were best."
                ),
                Triple(
                    PASTA,
                    1,
                    "Add tomatoes, cooked borlotti beans and stock; simmer 20 minutes."
                ),
                Triple(TOMATO_PLAN, 1, "Tomato plan")
            ),
            results.map { Triple(it.note.file.path.value, it.matchCount, it.snippet) }
        )
    }

    @Test
    fun `1_6-05 a tag finds frontmatter tags and nested tags, not other tags`() = runTest(
        testDispatcher
    ) {
        val results = searchContent(VAULT, loadNotes(), "#recipe")

        assertEquals(
            listOf(AREPAS to null, CAFE to "#recipe/drinks", PASTA to "#recipe"),
            results.map {
                it.note.file.path.value to it.snippet
            }
        )
    }

    @Test
    fun `1_6-07 the travel tag finds the note tagged in its frontmatter and the journal entry`() = runTest(
        testDispatcher
    ) {
        val results = searchContent(VAULT, loadNotes(), "#travel")

        assertEquals(
            listOf(JOURNAL_21 to "#journal #travel", LISBON to null),
            results.map {
                it.note.file.path.value to it.snippet
            }
        )
    }

    private suspend fun loadNotes(): Collection<NoteEntry> {
        val observeVaultTree = ObserveVaultTreeUseCase(
            OkioNoteScanner(
                FileSystem.SYSTEM,
                dispatchers
            ),
            OkioNoteMetadataReader(
                FileSystem.SYSTEM,
                dispatchers
            ),
            FakeFileWatcher(),
            FakeNoteMetadataCache()
        )

        return (observeVaultTree(vaultPath = VAULT).first() as Outcome.Success).value.notes.values
    }

    companion object {
        private const val AREPAS = "Recipes/Arepas.md"
        private const val CAFE = "Recipes/Café con leche.md"
        private const val JOURNAL_20 = "Journal/2026-10-20.md"
        private const val JOURNAL_21 = "Journal/2026-10-21.md"
        private const val LISBON = "Travel/Lisbon trip.md"
        private const val PASTA = "Recipes/Pasta e fagioli.md"
        private const val TOMATO_PLAN = "Projects/Garden/Tomato plan.md"
        private val VAULT = ("../smoke-data/vaults".toPath() / "Personal Notes").toString()
    }
}
