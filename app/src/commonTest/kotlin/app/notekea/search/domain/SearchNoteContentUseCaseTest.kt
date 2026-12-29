package app.notekea.search.domain

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.MarkdownLineStripper
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class SearchNoteContentUseCaseTest {
    private val store = FakeNoteContentStore().apply { suspendsLikeDisk = true }

    @Test
    fun `every word must appear in the body, ignoring case and accents, most matches first`() = runTest {
        val notes = notesWith(
            AREPAS to
                "# Arepas\n\nMix the corn flour with water.\nCorn arepas go well with café.\n",
            PASTA to "Beans and corn.\n",
            WELCOME to "Hello\n"
        )

        val search = search()

        assertEquals(
            listOf(AREPAS to 2, PASTA to 1),
            search(VAULT, notes, "corn").map {
                it.note.file.path.value to it.matchCount
            }
        )

        assertEquals(
            listOf(AREPAS),
            search(VAULT, notes, "CORN cafe").map { it.note.file.path.value }
        )
    }

    // A letter with two accents keeps one apart, in the middle of its word.
    @Test
    fun `a word is found past an accent that joins no letter, and an emoji's mark alone finds nothing`() = runTest {
        val notes = notesWith(AREPAS to "Market \u1ECD\u0301j\u1ECD\u0301 today.\n")

        val found = listOf("ojo", "\u1ECD\u0301j\u1ECD\u0301", "\uFE0F").map { query ->
            search()(VAULT, notes, query).flatMap { it.ranges }
        }

        assertEquals(listOf(listOf(7..10), listOf(7..10), emptyList()), found)
    }

    // Cut by Char, the two halves of an emoji or a rare ideograph never matched in a text with an emoji's mark.
    @Test
    fun `an emoji or a rare ideograph is found in a text with an emoji's mark`() = runTest {
        val notes = notesWith(AREPAS to "\u26A0\uFE0F Go \uD83D\uDE80 \uD83C\uDFDD\uFE0F \uD842\uDFB7\u91CE\n")

        val found = listOf("\uD83D\uDE80", "\uD83C\uDFDD\uFE0F", "\uD842\uDFB7").map { query ->
            search()(VAULT, notes, query).flatMap { it.ranges }
        }

        assertEquals(listOf(listOf(6..7), listOf(9..10), listOf(13..14)), found)
    }

    @Test
    fun `the snippet is the first matching line with the matches highlighted`() = runTest {
        val notes = notesWith(AREPAS to "# Arepas\n\n  Mix the corn flour, more corn.\n")

        assertEquals(
            "Mix the corn flour, more corn." to listOf(8..11, 25..28),
            search()(VAULT, notes, "corn").single().let {
                it.snippet to it.ranges
            }
        )
    }

    // Enter before the hybrid answer must not open the note without its passage.
    @Test
    fun `a result knows its line, so the note opens there before the hybrid search answers`() = runTest {
        val body = "# Corn\n\nMix the corn flour, more corn.\nServe warm.\n"
        val line = search()(VAULT, notesWith(AREPAS to body), "corn").single().line

        assertEquals(
            "Mix the corn flour, more corn.",
            line?.let { body.substring(it) }
        )
    }

    @Test
    fun `the snippet quotes the line the note opens at, and a tag alone opens no line`() = runTest {
        val notes = notesWith(AREPAS to "# Arepas on a hot pan\n\nA pan and a hot pan, a pan.\n#recipe\n")

        val words = search()(VAULT, notes, "pan").single()
        val tag = search()(VAULT, notes, "#recipe").single()

        assertEquals(
            "A pan and a hot pan, a pan." to null,
            words.snippet to tag.line
        )
    }

    @Test
    fun `a long line is shortened around the first match`() = runTest {
        val line = "a".repeat(n = 100) + " corn " + "b".repeat(200)
        val result = search()(VAULT, notesWith(AREPAS to line), "corn").single()
        val snippet = result.snippet.orEmpty()

        assertEquals(
            Triple(true, true, "corn"),
            Triple(
                snippet.startsWith("…"),
                snippet.endsWith("…"),
                snippet.substring(result.ranges.single())
            )
        )
    }

    @Test
    fun `the frontmatter is not searched as text`() = runTest {
        val notes = notesWith(AREPAS to "---\ntags: [recipe]\n---\nCorn.\n")

        assertEquals(
            emptyList(),
            search()(VAULT, notes, "tags")
        )
    }

    @Test
    fun `a tag matches the frontmatter or the text, nested tags too, but not code or longer tags`() = runTest {
        val tagged = entry(
            AREPAS,
            metadata = NoteFixtures.tags("Recipe")
        )

        store.texts[tagged.file.path] = "---\ntags: [Recipe]\n---\nCorn.\n"

        val notes = listOf(tagged) + notesWith(
            PASTA to "Dinner #recipe/venezuelan tonight\n",
            WELCOME to "```\n#recipe\n```\n",
            IDEAS to "#recipes are many\n"
        )

        assertEquals(
            // One match each, so by name.
            listOf(AREPAS to emptyList(), PASTA to listOf(7..24)),
            search()(VAULT, notes, "#recipe").map {
                it.note.file.path.value to it.ranges
            }
        )
    }

    @Test
    fun `a second search reads only the notes that changed and forgets removed ones`() = runTest {
        val notes = notesWith(AREPAS to "Corn\n", PASTA to "Beans\n")
        val search = search()
        search(VAULT, notes, "corn")
        store.reads.clear()

        val changed = notes[1].copy(
            notes[1].file.copy(
                modifiedAt = notes[1].file.modifiedAt?.plus(1.seconds)
            )
        )

        store.texts[changed.file.path] = "Beans and corn\n"
        val results = search(VAULT, listOf(changed), "corn")

        assertEquals(
            listOf(RelativePath(PASTA)) to listOf(PASTA),
            store.reads.toList() to results.map { it.note.file.path.value }
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `a cancelled search stops reading`() = runTest {
        val notes = notesWith(
            *(1..200)
                .map {
                    "Note $it.md" to "Corn\n"
                }.toTypedArray()
        )

        val search = search()

        val job = launch { search(VAULT, notes, "corn") }

        // Cancelled in the middle of the second batch of reads, as the next keystroke would.
        store.onRead = {
            if (store.reads.size == CANCEL_AFTER_READS) job.cancel()
        }

        runCurrent()

        assertTrue(
            store.reads.size <= READS_IN_TWO_BATCHES,
            "${store.reads.size} reads"
        )
    }

    @Test
    fun `an empty search finds nothing and reads nothing`() = runTest {
        val notes = notesWith(AREPAS to "Corn\n")

        assertEquals(
            emptyList<ContentSearchResult>() to 0,
            search()(VAULT, notes, "  ") to store.reads.size
        )
    }

    @Test
    fun `a link to a heading and inline code hold no tag, as the note's own tags say`() = runTest {
        val notes = notesWith(
            AREPAS to "[[#Heading]] [a](#heading) `#heading`\n",
            IDEAS to "#heading\n"
        )

        assertEquals(
            listOf(IDEAS),
            search()(VAULT, notes, "#heading").map { it.note.file.path.value }
        )
    }

    @Test
    fun `a tag after a link or code is highlighted where it is`() = runTest {
        val notes = notesWith(AREPAS to "[[Pasta]] and `code` then #corn\n")

        val result = search()(VAULT, notes, "#corn").single()

        assertEquals(
            listOf("#corn"),
            result.ranges.map { result.snippet.orEmpty().substring(it) }
        )
    }

    private fun TestScope.search(): SearchNoteContentUseCase {
        return SearchNoteContentUseCase(
            NoteTextCache(
                store
            ),
            NaturalNameComparator(),
            MarkdownLineStripper(),
            FakeAppDispatchers(
                StandardTestDispatcher(testScheduler)
            )
        )
    }

    private fun notesWith(vararg texts: Pair<String, String>): List<NoteEntry> = texts.map { (path, text) ->
        store.texts[RelativePath(path)] = text
        entry(path)
    }

    @Test
    fun `a tag after a shorter fence inside a longer one is code`() = runTest {
        val notes = notesWith(AREPAS to "````\n```\n#corn\n````\n", IDEAS to "#corn\n")

        assertEquals(
            listOf(IDEAS),
            search()(VAULT, notes, "#corn").map { it.note.file.path.value }
        )
    }

    companion object {
        private const val AREPAS = "Recipes/Arepas.md"
        private const val CANCEL_AFTER_READS = 40
        private const val READS_IN_TWO_BATCHES = 64
        private const val IDEAS = "Ideas.md"
        private const val PASTA = "Recipes/Pasta e fagioli.md"
        private const val WELCOME = "Welcome.md"
    }
}
