package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A changed page gets its new text under what was written above it, a new section page becomes a note, the rest stays.
 */
class UpdateWebSourcesTest {
    private val engine = FakeLlmEngine().apply {
        readiness = Outcome.Failure(LlmError.NoModel)
    }
    private val contents = FakeNoteContentStore()
    private val scanner = FakeNoteScanner()
    private val operations = FakeNoteFileOperations()

    private val articles = mutableMapOf(
        "https://x.com/docs" to "Intro, rewritten this week.",
        "https://x.com/docs/axiom" to "Send traces to Axiom.",
        "https://x.com/docs/datadog" to "Send traces to Datadog.",
        "https://y.com/sleep" to "Sleep sorts what was learned."
    )

    // "/docs/latest" answers as "/docs/axiom", as a site that redirects does.
    private val redirects = mutableMapOf<String, String>()
    private var onFetch: (String) -> Unit = {}

    // The pages whose time ran out before they had loaded.
    private val stillLoading = mutableSetOf<String>()

    private val fetcher = PageFetcher { asked ->
        val url = redirects[asked] ?: asked
        onFetch(url)

        if (url in articles) {
            Outcome.Success(
                FetchedPage(url, links, url !in stillLoading)
            )
        } else {
            Outcome.Failure(PageProblem.REFUSED)
        }
    }

    private var links = "<a href=/docs/axiom>Axiom</a> <a href=/docs/datadog>Datadog</a>"

    private val clipWebPage = ClipWebPageUseCase(
        fetcher,
        { page ->
            Outcome.Success(articleOf(page, articles.getValue(page.url)))
        },
        engine,
        SupportCheck(engine)
    )

    private val notes = WebSourceNotes(
        clipWebPage,
        findSectionWith(fetcher),
        scanner,
        contents,
        operations
    )

    private val update = UpdateWebSourcesUseCase(notes)

    private fun note(
        path: String,
        source: String,
        original: String,
        above: String = "",
        isMarked: Boolean = true
    ) {
        val text = "---\nsource: \"$source\"\nclipped: 2026-10-01\n---\n\n# Title\n\n$above" +
            "## Original text\n\n$original\n"

        contents.texts[RelativePath(path)] = if (isMarked) WebSourceNote.marked(text) else text
        scanner.addNote(NoteFile(RelativePath(path), null, null))
    }

    private fun textOf(path: String): String = contents.texts.getValue(RelativePath(path))

    @Test
    fun `a changed page keeps what was written above it, a new page joins its index, the rest stay`() = runTest {
        note(
            "web sources/Docs.md",
            "https://x.com/docs",
            "Intro, as it was.",
            "My own line.\n\n## Pages\n\n- [[docs/Axiom|Axiom]]\n\n"
        )

        note(
            "web sources/docs/Axiom.md",
            "https://x.com/docs/axiom",
            "Send traces to Axiom."
        )

        note(
            "web sources/Sleep.md",
            "https://y.com/sleep",
            "Sleep sorts what was learned."
        )

        note(
            "Recipes/Arepas.md",
            "https://x.com/docs",
            "Not a web source."
        )

        val rewritten = mutableListOf<RelativePath>()

        val steps = update(
            "/vault",
            RelativePath("web sources"),
            "2026-11-13"
        ) { rewritten += it }.toList()

        val index = contents.texts.getValue(RelativePath("web sources/Docs.md"))

        assertEquals(
            listOf<Any?>(
                UpdateStep.Done(
                    listOf(RelativePath("web sources/Docs.md")),
                    listOf(RelativePath("web sources/docs/Datadog.md")),
                    2,
                    0
                ),
                // The index's article first, then its list of pages.
                listOf(RelativePath("web sources/Docs.md"), RelativePath("web sources/Docs.md")),
                true,
                true,
                true,
                "Send traces to Datadog.",
                "Not a web source."
            ),
            listOf(
                steps.last(),
                rewritten,
                "My own line." in index && "clipped: 2026-11-13" in index,
                index.trimEnd().endsWith("$ORIGINAL\n\nIntro, rewritten this week."),
                "- [[docs/Axiom|Axiom]]\n- [[docs/Datadog|Datadog]] ([page](https://x.com/docs/datadog))" in index,
                WebSourceNote.originalOf(
                    textOf("web sources/docs/Datadog.md")
                ),
                WebSourceNote.originalOf(textOf("Recipes/Arepas.md"))
            )
        )
    }

    @Test
    fun `what the person writes under an article stays while its page says the same`() = runTest {
        val clipped = clippedSleep("Sleep sorts what was learned.")
        val written = textOf(clipped.value) + "\nMy own thoughts.\n"
        contents.texts[clipped] = written

        val done = update("/vault", clipped, "2026-11-13").toList().last()

        assertEquals(
            listOf<Any?>(UpdateStep.Done(unchanged = 1), written),
            listOf(done, contents.texts[clipped])
        )
    }

    @Test
    fun `a note whose article the person wrote in is left as it is when its page changes, and said`() = runTest {
        val clipped = clippedSleep("Sleep matters.")
        val written = textOf(clipped.value).replace("matters", "matters a lot")
        contents.texts[clipped] = written

        val done = update("/vault", clipped, "2026-11-13").toList().last()

        assertEquals(
            listOf<Any?>(UpdateStep.Done(edited = listOf(clipped)), written),
            listOf(done, contents.texts[clipped])
        )
    }

    @Test
    fun `an article nobody wrote in takes each change of its page, with no copy kept`() = runTest {
        val clipped = clippedSleep("Sleep matters.")

        val originals = listOf("Sleep sorts what was learned.", "Sleep heals.").map { article ->
            articles["https://y.com/sleep"] = article
            update("/vault", clipped, "2026-11-13").toList()
            WebSourceNote.originalOf(textOf(clipped.value))
        }

        assertEquals(
            listOf("Sleep sorts what was learned.", "Sleep heals.") to setOf(clipped),
            originals to contents.texts.keys.toSet()
        )
    }

    @Test
    fun `a note that does not say what was clipped keeps a copy in the vault's trash before it changes, and is named`() =
        runTest {
            val path = RelativePath("web sources/Sleep.md")
            note(path.value, "https://y.com/sleep", "Old text.\n\nMine, perhaps.", isMarked = false)
            val before = textOf("web sources/Sleep.md")

            val done = update("/vault", path, "2026-11-13").toList().last()

            assertEquals(
                listOf<Any?>(
                    UpdateStep.Done(listOf(path), copied = listOf(path)),
                    before,
                    "Sleep sorts what was learned."
                ),
                listOf(done, textOf(".trash/Sleep.md"), WebSourceNote.originalOf(textOf("web sources/Sleep.md")))
            )
        }

    // The review of the word lists: the extractor gave more of each page, and every clip was taken for changed.
    @Test
    fun `a page read another way is not a changed page, and its next change is`() = runTest {
        val url = "https://y.com/sleep"
        val path = RelativePath("web sources/Sleep.md")

        val runs = listOf(true, false).map { isMarked ->
            note(path.value, url, "Sleep matters.\n\nIt heals.", isMarked = isMarked)
            contents.texts[path] = textOf(path.value).replace("hash: \"${ArticleMark.EXTRACTION}-", "hash: \"")

            val steps = listOf(
                "Sleep matters.\n\nA part left out before.\n\nIt heals.",
                "Sleep matters.\n\nA part left out before.\n\nIt heals.",
                "Sleep matters.\n\nA part left out before.\n\nIt heals, they say."
            ).map { article ->
                articles[url] = article
                update("/vault", path, "2026-11-13").toList().last() to WebSourceNote.originalOf(textOf(path.value))
            }

            steps
        }

        val same = UpdateStep.Done(unchanged = 1) to "Sleep matters.\n\nIt heals."
        val last = "Sleep matters.\n\nA part left out before.\n\nIt heals, they say."

        assertEquals(
            listOf(
                listOf(same, same, UpdateStep.Done(listOf(path)) to last),
                listOf(same, same, UpdateStep.Done(listOf(path), copied = listOf(path)) to last)
            ),
            runs
        )
    }

    // The second review of the word lists: a page that read the same left the old mark, and its next change, months
    // later, was taken for another way of reading it.
    @Test
    fun `an unchanged page brings an old mark up to date, so what the page adds later is a change`() = runTest {
        val path = RelativePath("web sources/Sleep.md")
        val article = "Sleep sorts what was learned."
        val more = "$article\n\nIt heals."

        val runs = listOf(true, false).map { isMarked ->
            articles["https://y.com/sleep"] = article
            note(path.value, "https://y.com/sleep", article, isMarked = isMarked)
            val current = WebSourceNote.marked(textOf(path.value))
            contents.texts[path] = textOf(path.value).replace("hash: \"${ArticleMark.EXTRACTION}-", "hash: \"")

            val unchanged = update("/vault", path, "2026-11-13").toList().last()
            val isUpToDate = textOf(path.value) == current
            articles["https://y.com/sleep"] = more
            val changed = update("/vault", path, "2026-11-13").toList().last()

            listOf(unchanged, isUpToDate, changed, WebSourceNote.originalOf(textOf(path.value)))
        }

        val told = listOf(UpdateStep.Done(unchanged = 1), true, UpdateStep.Done(listOf(path)), more)
        assertEquals(listOf(told, told), runs)
    }

    @Test
    fun `a page read another way whose article was replaced is changed, unless the person edited the note`() = runTest {
        val found = listOf("matters", "is good").map { written ->
            val path = clippedSleep("Sleep matters.\n\nIt heals.")
            contents.texts[path] =
                textOf(path.value).replace("hash: \"${ArticleMark.EXTRACTION}-", "hash: \"").replace("matters", written)

            listOf("Sleep sorts.\n\nMore.\n\nIt heals.", "Sleep sorts.\n\nMore.\n\nIt heals us.").map { article ->
                articles["https://y.com/sleep"] = article
                update("/vault", path, "2026-11-13").toList().last()
            }
        }

        val path = RelativePath("web sources/Sleep.md")
        val changed = UpdateStep.Done(listOf(path))

        assertEquals(
            listOf(
                listOf(changed, changed),
                listOf(UpdateStep.Done(unchanged = 1), UpdateStep.Done(edited = listOf(path)))
            ),
            found
        )
    }

    // A slow site gave 60 % of a page at the limit, which was written over the copy as its new text.
    @Test
    fun `a page that had not finished loading never takes the place of its copy, nor joins the index`() = runTest {
        note("web sources/Docs.md", "https://x.com/docs", "Intro.", "## Pages\n\n- [[docs/Axiom|Axiom]]\n\n")
        note("web sources/docs/Axiom.md", "https://x.com/docs/axiom", "Send traces to Axiom, whole.")
        stillLoading += listOf("https://x.com/docs/axiom", "https://x.com/docs/datadog")

        val done = update("/vault", RelativePath("web sources"), "2026-11-13").toList().last()

        assertEquals(
            UpdateStep.Done(listOf(RelativePath("web sources/Docs.md")), failed = 1) to "Send traces to Axiom, whole.",
            done to WebSourceNote.originalOf(textOf("web sources/docs/Axiom.md"))
        )
    }

    @Test
    fun `a clip of a page that had not finished loading says so, until an update reads it whole`() = runTest {
        val path = RelativePath("web sources/Sleep.md")
        val url = "https://y.com/sleep"
        val whole = articles.getValue(url)

        val runs = listOf("Sleep sorts.", whole).map { clipped ->
            val clip = WebClip(url, "Sleep", "", Article("Sleep", listOf(clipped)), isWhole = false)
            contents.texts[path] = WebClipNote.textOf(clip, "2026-11-01")
            scanner.addNote(NoteFile(path, null, null))
            val isSaid = WebClipNote.PART_LOADED in textOf(path.value)

            update("/vault", path, "2026-11-13").toList()
            Triple(isSaid, WebClipNote.PART_LOADED in textOf(path.value), WebSourceNote.originalOf(textOf(path.value)))
        }

        assertEquals(List(2) { Triple(true, false, whole) }, runs)
    }

    @Test
    fun `a note without the original text's heading is the person's own, and never gets the article`() = runTest {
        val path = RelativePath("web sources/Sleep.md")
        val own = "---\nsource: \"https://y.com/sleep\"\n---\n\n# Sleep\n\nMy summary.\n"
        contents.texts[path] = own
        scanner.addNote(NoteFile(path, null, null))

        val done = update("/vault", path, "2026-11-13").toList().last()

        assertEquals(
            listOf<Any?>(UpdateStep.Done(unchanged = 1), own),
            listOf(done, contents.texts[path])
        )
    }

    private fun clippedSleep(original: String): RelativePath {
        val path = RelativePath("web sources/Sleep.md")
        note(path.value, "https://y.com/sleep", original)
        return path
    }

    @Test
    fun `only the note asked is read again, alone as it was clipped, and a page that fails is left`() = runTest {
        note(
            "web sources/Sleep.md",
            "https://y.com/sleep",
            "Old text."
        )

        note(
            "web sources/Gone.md",
            "https://y.com/gone",
            "Kept as it is."
        )

        val sleep = update(
            "/vault",
            RelativePath("web sources/Sleep.md"),
            "2026-11-13"
        ).toList()

        val gone = update(
            "/vault",
            RelativePath("web sources/Gone.md"),
            "2026-11-13"
        ).toList()

        assertEquals(
            listOf<Any?>(
                listOf(
                    UpdateStep.Reading(0, 1, "https://y.com/sleep")
                ),
                UpdateStep.Done(listOf(RelativePath("web sources/Sleep.md"))),
                UpdateStep.Done(failed = 1),
                "Kept as it is."
            ),
            listOf(
                sleep.filterIsInstance<UpdateStep.Reading>(),
                sleep.last(),
                gone.last(),
                WebSourceNote.originalOf(textOf("web sources/Gone.md"))
            )
        )
    }

    // The code review of 2026-11-13: the notes were read when the update began and written minutes later.
    @Test
    fun `what the person writes in a note while the update runs is kept`() = runTest {
        note("web sources/Sleep.md", "https://y.com/sleep", "Old text.")

        val path = RelativePath("web sources/Sleep.md")

        onFetch = {
            contents.texts[path] = contents
                .texts
                .getValue(path)
                .replace("# Title", "# Title\n\nWritten meanwhile.")
        }

        update("/vault", path, "2026-11-13").toList()

        val text = contents.texts.getValue(path)

        assertEquals(
            listOf(true, true),
            listOf("Written meanwhile." in text, "Sleep sorts what was learned." in text)
        )
    }

    @Test
    fun `a new page never takes the name of a note the person keeps in the section's folder`() = runTest {
        note(
            "web sources/Docs.md",
            "https://x.com/docs",
            "Intro, rewritten this week.",
            "## Pages\n\n- [[docs/Axiom|Axiom]]\n\n"
        )

        note(
            "web sources/docs/Axiom.md",
            "https://x.com/docs/axiom",
            "Send traces to Axiom."
        )

        val mine = RelativePath("web sources/docs/Datadog.md")
        contents.texts[mine] = "My own note on Datadog."
        scanner.addNote(NoteFile(mine, null, null))

        val done = update(
            vaultPath = "/vault",
            target = RelativePath("web sources"),
            today = "2026-11-13"
        ).toList().last() as UpdateStep.Done

        assertEquals(
            listOf<Any>(
                "My own note on Datadog.",
                listOf(RelativePath("web sources/docs/Datadog 2.md"))
            ),
            listOf(contents.texts.getValue(mine), done.added)
        )
    }

    // The code review of 2026-11-13: a page the person deleted from a section came back at every update.
    @Test
    fun `a page the index lists whose note the person deleted is not clipped back`() = runTest {
        note(
            "web sources/Docs.md",
            "https://x.com/docs",
            "Intro, rewritten this week.",
            "## Pages\n\n- [[docs/Axiom|Axiom]]\n- [[docs/Datadog|Datadog]]\n\n"
        )

        note(
            "web sources/docs/Axiom.md",
            "https://x.com/docs/axiom",
            "Send traces to Axiom."
        )

        val done = update(
            vaultPath = "/vault",
            target = RelativePath("web sources"),
            today = "2026-11-13"
        ).toList().last() as UpdateStep.Done

        assertEquals(emptyList(), done.added)
    }

    // The index keeps the name as it was made then, "acme inc.", and a new page's is "Acme Inc".
    @Test
    fun `a deleted page an old index lists with a dot at its end is not clipped back`() = runTest {
        links = "<a href=/docs/axiom>Axiom</a> <a href=/docs/acme-inc.>Acme</a>"
        articles["https://x.com/docs/acme-inc."] = "Send traces to Acme."

        note(
            "web sources/Docs.md",
            "https://x.com/docs",
            "Intro, rewritten this week.",
            "## Pages\n\n- [[docs/Axiom|Axiom]]\n- [[docs/Acme-inc.|Acme-inc.]]\n\n"
        )

        note("web sources/docs/Axiom.md", "https://x.com/docs/axiom", "Send traces to Axiom.")

        val done = update("/vault", RelativePath("web sources"), "2026-11-13").toList().last() as UpdateStep.Done

        assertEquals(emptyList(), done.added)
    }

    // The page was written over what was saved between the note's reading and its writing.
    @Test
    fun `a note saved as its page is about to be written keeps what was saved`() = runTest {
        note("web sources/Sleep.md", "https://y.com/sleep", "Old text.")
        val path = RelativePath("web sources/Sleep.md")
        val saved = textOf(path.value) + "Written meanwhile."

        onFetch = {
            contents.staleReads += textOf(path.value)
            contents.texts[path] = saved
        }

        val done = update("/vault", path, "2026-11-13").toList().last()

        assertEquals(
            listOf<Any?>(UpdateStep.Done(failed = 1), saved),
            listOf(done, contents.texts[path])
        )
    }

    @Test
    fun `a link that redirects to a page a note has is not a new page, however often it is updated`() = runTest {
        links = "<a href=/docs/latest>Axiom</a>"
        redirects["https://x.com/docs/latest"] = "https://x.com/docs/axiom"

        note(
            "web sources/Docs.md",
            "https://x.com/docs",
            "Intro, rewritten this week.",
            "## Pages\n\n- [[docs/Axiom|Axiom]]\n\n"
        )

        note(
            "web sources/docs/Axiom.md",
            "https://x.com/docs/axiom",
            "Send traces to Axiom."
        )

        val runs = (1..2).map {
            update(
                "/vault",
                RelativePath("web sources"),
                "2026-11-13"
            ).toList().last()
        }

        assertEquals(
            List(2) { UpdateStep.Done(unchanged = 2) },
            runs
        )
    }

    @Test
    fun `a note with Windows line ends is the same note, a heading of the person's is not the article's, a wall is no update`() {
        val windows = "---\r\nsource: \"https://y.com/a\"\r\nclipped: 2026-10-01\r\n---\r\n\r\n# A\r\n\r\n" +
            "### Original text\r\n\r\nMine.\r\n\r\n## Original text\r\n\r\nLine one.\r\n\r\nLine two.\r\n"

        val rewritten = WebSourceNote.updated(
            windows,
            "New one.\n\nNew two.",
            "2026-11-13"
        )

        val long = "word ".repeat(200)

        assertEquals(
            listOf<Any>(true, true, true, false, true),
            listOf(
                WebSourceNote.isSame(windows, "Line one.\n\nLine two."),
                "### Original text\r\n\r\nMine.\r\n\r\n## Original text\r\n\r\nNew one.\r\n\r\nNew two.\r\n" in
                    rewritten,
                "clipped: 2026-11-13\r\n" in rewritten,
                "\n" in rewritten.replace("\r\n", ""),
                WebSourceNote.looksGone(
                    "## Original text\n\n$long",
                    "Accept our cookies to go on."
                )
            )
        )
    }

    @Test
    fun `new pages join the list above the original text, never a list inside the article`() {
        val index = "# Docs\n\n## Pages\n\n- [[docs/Axiom|Axiom]]\n\n## Original text\n\n- [[not a page]]\n"

        assertEquals(
            "# Docs\n\n## Pages\n\n- [[docs/Axiom|Axiom]]\n- [[docs/Datadog|Datadog]] ([page](https://x.com/b))\n\n" +
                "## Original text\n\n- [[not a page]]\n",
            WebSourceNote.withPages(index, listOf(ListedPage("docs", "Datadog", "https://x.com/b")))
        )
    }

    // The redundancy review of 2026-12-21: a new page's note the disk refused stayed as an empty note.
    @Test
    fun `a new page whose note cannot be written leaves no empty note`() = runTest {
        note(
            "web sources/Docs.md",
            "https://x.com/docs",
            "Intro, rewritten this week.",
            "## Pages\n\n- [[docs/Axiom|Axiom]]\n\n"
        )

        note("web sources/docs/Axiom.md", "https://x.com/docs/axiom", "Send traces to Axiom.")

        val refused = RelativePath("web sources/docs/Datadog.md")
        contents.refused += refused

        val done = update("/vault", RelativePath("web sources"), "2026-11-13").toList().last() as UpdateStep.Done

        assertEquals(
            listOf<Any>(emptyList<RelativePath>(), false),
            listOf(done.added, refused in operations.existing)
        )
    }

    // The words were split without folding accents: "integración" missed the address's "integracion".
    @Test
    fun `without the model a page is found by the question's words, accents aside`() = runTest {
        links = "<a href=/docs/axiom>Axiom</a> <a href=/docs/integracion-datadog>Datadog</a>"

        note(
            "web sources/Docs.md",
            "https://x.com/docs",
            "Intro, rewritten this week.",
            "## Pages\n\n- [[docs/Axiom|Axiom]]\n\n"
        )

        note("web sources/docs/Axiom.md", "https://x.com/docs/axiom", "Send traces to Axiom.")

        val search = WebSourceSearch(
            notes,
            findSectionWith(fetcher),
            FakeTextEmbedder().apply { failure = EmbeddingError.EngineFailed }
        )

        assertEquals(
            listOf("https://x.com/docs/integracion-datadog"),
            search.pages("/vault", "¿Cómo va la integración?").map { it.url }
        )
    }

    // A section's folder is made in lowercase, and its pages were taken for new ones: "Docs.md" and "docs/Axiom.md".
    @Test
    fun `a section's index and its folder are one section, in whatever case the folder is`() = runTest {
        val added = listOf("docs", "Docs").map { folder ->
            contents.texts.clear()
            scanner.files.clear()

            note(
                "web sources/Docs.md",
                "https://x.com/docs",
                "Intro, rewritten this week.",
                "## Pages\n\n- [[$folder/Axiom|Axiom]]\n\n"
            )

            note("web sources/$folder/Axiom.md", "https://x.com/docs/axiom", "Send traces to Axiom.")

            val steps = update("/vault", RelativePath("web sources/$folder"), "2026-11-13").toList()
            steps.last()
        }

        assertEquals(
            listOf<UpdateStep>(
                UpdateStep.Done(added = listOf(RelativePath("web sources/docs/Datadog.md")), unchanged = 2),
                UpdateStep.Done(added = listOf(RelativePath("web sources/Docs/Datadog.md")), unchanged = 2)
            ),
            added
        )
    }

    @Test
    fun `a new page never takes the name of a note that writes its accents apart`() = runTest {
        note("web sources/Docs.md", "https://x.com/docs", "Intro.", "## Pages\n\n- [[docs/Axiom|Axiom]]\n\n")
        note("web sources/docs/Axiom.md", "https://x.com/docs/axiom", "Send traces to Axiom.")
        contents.texts[RelativePath("web sources/docs/Cafe\u0301.md")] = "Mine"
        scanner.addNote(NoteFile(RelativePath("web sources/docs/Cafe\u0301.md"), null, null))
        links = "<a href=/docs/axiom>Axiom</a> <a href=/docs/caf\u00E9>Caf\u00E9</a>"
        articles["https://x.com/docs/caf\u00E9"] = "Coffee."

        val done = update("/vault", RelativePath("web sources/docs"), "2026-11-13").toList().last() as UpdateStep.Done

        assertEquals(listOf("web sources/docs/Caf\u00E9 2.md"), done.added.map { it.value })
    }

    // A deleted page was known by its title: "Overview 2" came back at every update, as its page is called "Overview".
    @Test
    fun `a deleted page that shares its title with another stays deleted, and a new page of that title is clipped`() =
        runTest {
            links = "<a href=/docs/a/overview>A</a> <a href=/docs/b/overview>B</a>"
            articles["https://x.com/docs/a/overview"] = "About A."
            articles["https://x.com/docs/b/overview"] = "About B."
            note("web sources/Docs.md", "https://x.com/docs", "Intro, rewritten this week.", "## Pages\n\n")

            val first = addedByUpdate()
            val deleted = RelativePath("web sources/docs/Overview 2.md")
            contents.texts -= deleted
            scanner.files -= deleted
            val second = addedByUpdate()

            links += " <a href=/docs/c/overview>C</a>"
            articles["https://x.com/docs/c/overview"] = "About C."
            val third = addedByUpdate()

            assertEquals(
                listOf(
                    listOf("web sources/docs/Overview.md", "web sources/docs/Overview 2.md"),
                    emptyList(),
                    listOf("web sources/docs/Overview 3.md"),
                    emptyList()
                ),
                listOf(first, second, third, addedByUpdate())
            )
        }

    // The name of a page listed with what it is for was read with it, so its note came back once deleted.
    @Test
    fun `a deleted page listed with what it is for is not clipped back`() = runTest {
        note(
            "web sources/Docs.md",
            "https://x.com/docs",
            "Intro, rewritten this week.",
            "## Pages\n\n- [[docs/Axiom|Axiom]]\n- [[docs/Datadog|Datadog]] — Send traces and I/O to Datadog\n\n"
        )

        note("web sources/docs/Axiom.md", "https://x.com/docs/axiom", "Send traces to Axiom.")

        assertEquals(emptyList(), addedByUpdate())
    }

    // The notes an update adds, which the next one finds in the vault.
    private suspend fun addedByUpdate(): List<String> {
        val done = update("/vault", RelativePath("web sources"), "2026-12-29").toList().last() as UpdateStep.Done
        done.added.forEach { scanner.addNote(NoteFile(it, null, null)) }
        return done.added.map { it.value }
    }

    private companion object {
        const val ORIGINAL = "## Original text"
    }
}
