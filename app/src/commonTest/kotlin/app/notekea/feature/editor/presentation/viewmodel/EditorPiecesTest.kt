package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.editor.domain.blocks.PieceContent
import app.notekea.feature.editor.domain.blocks.PieceText
import app.notekea.feature.editor.domain.editing.FormatAction
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.PickerPurpose
import app.notekea.feature.editor.presentation.toolbar.FormatActions
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope

@OptIn(ExperimentalCoroutinesApi::class)
class EditorPiecesTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(testDispatcher)
    private val viewModel by lazy { fixture.create() }

    private val text: String get() = viewModel.buffer.text.toString()

    @BeforeTest
    fun setUp() {
        fixture.putOnDisk(NOTE, BODY)
    }

    @Test
    fun `the edit button opens each piece without its marks`() = runPieceTest {
        val contents = listOf(CODE, QUERY, LINK).map { piece ->
            send(EditorIntent.OnPieceEdit(rangeOf(piece)))
            viewModel.state.value.pieceDraft
                ?.content
        }

        assertEquals(
            listOf(
                PieceContent.Code("kotlin", "val a = 1"),
                PieceContent.Query("columns: [tags]"),
                PieceContent.Link("a site", "https://example.com", false)
            ),
            contents
        )
    }

    @Test
    fun `what the dialog saves takes the piece's place in the note, and is saved`() = runPieceTest {
        send(EditorIntent.OnPieceEdit(rangeOf(QUERY)))
        send(EditorIntent.OnPieceSave(PieceContent.Query("sort: title")))

        assertEquals(
            BODY.replace("columns: [tags]", "sort: title") to null,
            fixture.store.texts[NOTE] to viewModel.state.value.pieceDraft
        )
    }

    @Test
    fun `text that arrives above or beside a piece with its dialog open does not lose what is saved`() = runPieceTest {
        send(EditorIntent.OnPieceEdit(rangeOf(LINK)))
        viewModel.buffer.edit { replace(0, 0, "New ") }
        val start = viewModel.buffer.text.indexOf(LINK)
        send(EditorIntent.OnPieceSave(PieceContent.Link("b", "https://c.d", false)))
        val saved = text

        send(EditorIntent.OnPieceEdit(rangeOf("[b](https://c.d)")))
        viewModel.buffer.edit { replace(start, start, "beside ") }
        send(EditorIntent.OnLinkRemove)

        assertEquals(
            listOf("New " + BODY.replace(LINK, "[b](https://c.d)"), "New " + BODY.replace(LINK, "beside b"), null),
            listOf(saved, text, viewModel.state.value.pieceDraft)
        )
    }

    @Test
    fun `a piece between two changes of one reload is saved where it is`() = runPieceTest {
        send(EditorIntent.OnPieceEdit(rangeOf(LINK)))
        val changed = "Above\n\n" + BODY.replace("End", "The end\n\nBelow")
        viewModel.buffer.edit { replace(0, length, changed) }
        send(EditorIntent.OnPieceSave(PieceContent.Link("b", "https://c.d", false)))

        assertEquals(changed.replace(LINK, "[b](https://c.d)"), text)
    }

    @Test
    fun `a piece changed under its open dialog stays, and the dialog keeps what was written`() = runPieceTest {
        send(EditorIntent.OnPieceEdit(rangeOf(LINK)))
        val changed = BODY.replace("a site", "another")
        viewModel.buffer.edit { replace(0, length, changed) }
        val written = PieceContent.Link("b", "https://c.d", false)
        send(EditorIntent.OnPieceSave(written))
        val draft = viewModel.state.value.pieceDraft

        assertEquals(listOf(changed, written, true), listOf(text, draft?.content, draft?.isGone))
    }

    @Test
    fun `a removed link leaves its text`() = runPieceTest {
        send(EditorIntent.OnPieceEdit(rangeOf(LINK)))
        send(EditorIntent.OnLinkRemove)

        assertEquals(BODY.replace(LINK, "a site"), text)
    }

    @Test
    fun `a link's note is chosen in the search, and its text is kept`() = runPieceTest {
        val found = listOf("Arepas", "C# notes").map { name ->
            send(EditorIntent.OnPieceEdit(rangeOf(LINK)))
            val typed = PieceContent.Link("the dish", "Wrong", true)
            send(EditorIntent.OnLinkNotePick(typed))
            val isPicking = viewModel.state.value.pickerPurpose == PickerPurpose.PIECE_LINK
            send(EditorIntent.OnNotePicked(noteLink(name)))
            val draft = checkNotNull(viewModel.state.value.pieceDraft)
            val isStillPicking = viewModel.state.value.pickerPurpose == PickerPurpose.PIECE_LINK
            send(EditorIntent.OnPieceClose)
            Triple(isPicking, isStillPicking, PieceText.write(draft.content))
        }

        assertEquals(
            listOf(
                Triple(true, false, "[[Arepas|the dish]]"),
                Triple(true, false, "[the dish](C%23%20notes.md)")
            ) to BODY,
            found to text
        )
    }

    @Test
    fun `a search left with no note chosen gives the dialog back as it was`() = runPieceTest {
        send(EditorIntent.OnPieceEdit(rangeOf(LINK)))
        val typed = PieceContent.Link("the dish", "Arepas", true)
        send(EditorIntent.OnLinkNotePick(typed))
        send(EditorIntent.OnPickerDismissed)
        val draft = viewModel.state.value.pieceDraft
        val isPicking = viewModel.state.value.pickerPurpose == PickerPurpose.PIECE_LINK

        assertEquals(typed to false, draft?.content to isPicking)
    }

    @Test
    fun `a picture takes a width, and leaves the note alone, its file staying in the vault`() = runPieceTest {
        send(EditorIntent.OnEmbedResize(rangeOf(FILE), 200))
        val resized = text
        val range = rangeOf("![[photo.png|200]]")
        send(EditorIntent.OnCardRemove(range))

        assertEquals(
            listOf(BODY.replace(FILE, "![[photo.png|200]]"), BODY.replace("$FILE\n", "")),
            listOf(resized, text)
        )
    }

    @Test
    fun `new code is written in its dialog, with the selection in it, and goes in the note once saved`() =
        runPieceTest {
            val selected = rangeOf("End")
            select(selected)
            val empty = PieceContent.Code("python", "")
            send(EditorIntent.OnPieceAdd(empty))
            val before = text to viewModel.state.value.pieceDraft
                ?.content
            val code = PieceContent.Code("python", "End = 1")
            send(EditorIntent.OnPieceSave(code))

            assertEquals(
                listOf(
                    BODY to PieceContent.Code("python", "End"),
                    BODY.replace("End", "\n```python\nEnd = 1\n```\n\n")
                ),
                listOf(before, text)
            )
        }

    @Test
    fun `a new web link takes the selected words, and goes in their place once saved`() = runPieceTest {
        select(rangeOf("End"))
        send(EditorIntent.OnPieceAdd(FormatActions.NEW_WEB_LINK))
        val opened = viewModel.state.value.pieceDraft
            ?.content
        val link = PieceContent.Link("End", "https://a.org", false)
        send(EditorIntent.OnPieceSave(link))

        assertEquals(link.copy(address = "") to BODY.replace("End", "[End](https://a.org)"), opened to text)
    }

    @Test
    fun `a new link to YouTube is its video, with the video's title when it has no text`() = runPieceTest {
        fixture.youTube.titles["abcdefghijk"] = "A video"
        viewModel.buffer.edit { selection = TextRange(length) }
        send(EditorIntent.OnPieceAdd(FormatActions.NEW_WEB_LINK))
        val link = PieceContent.Link("", VIDEO, false)
        send(EditorIntent.OnPieceSave(link))

        assertEquals("![A video]($VIDEO)", text.trim().lines().last())
    }

    @Test
    fun `a new link to YouTube is its video under a line of code that begins with a pipe, and a link in a table`() =
        runPieceTest {
            val added = listOf("| grep foo", "| A |\n| --- |\n| x").map { note ->
                write(note, note)
                send(EditorIntent.OnPieceAdd(FormatActions.NEW_WEB_LINK))
                send(EditorIntent.OnPieceSave(PieceContent.Link("Its title", VIDEO, false)))
                text.contains("![Its title]")
            }

            assertEquals(listOf(true, false), added)
        }

    @Test
    fun `a video's new address takes the old one's place`() = runPieceTest {
        viewModel.buffer.edit { append("\n\n![Old](https://youtu.be/lmnopqrstuv)") }
        val range = rangeOf("![Old](https://youtu.be/lmnopqrstuv)")
        send(EditorIntent.OnPieceEdit(range))
        val video = PieceContent.Title("Old", VIDEO)
        send(EditorIntent.OnPieceSave(video))

        assertEquals("$BODY\n\n![Old]($VIDEO)" to listOf("abcdefghijk"), text to fixture.youTube.fetched)
    }

    @Test
    fun `new code does not take a selected card's Markdown as its text`() = runPieceTest {
        select(rangeOf(FILE))
        val empty = PieceContent.Code("", "")
        send(EditorIntent.OnPieceAdd(empty))
        assertEquals(
            empty,
            viewModel.state.value.pieceDraft
                ?.content
        )
    }

    @Test
    fun `what the toolbar inserts with a card selected goes on a line under it`() = runPieceTest {
        select(rangeOf(FILE))
        send(EditorIntent.OnFormat(FormatAction.Wrap(MarkdownSyntax.BOLD, "bold")))

        assertEquals(BODY.replace(FILE, "$FILE\n**bold**"), text)
    }

    @Test
    fun `Embed a note shows the note looked for, and a link asked for later is a link`() = runPieceTest {
        placeCursor("End")
        send(EditorIntent.OnNoteEmbedRequest)
        send(EditorIntent.OnNotePicked(noteLink("Masa")))
        val embedded = text
        send(EditorIntent.OnNoteEmbedRequest)
        send(EditorIntent.OnPickerDismissed)
        send(EditorIntent.OnNotePicked(noteLink("Salsa")))

        assertEquals(
            listOf(true, true, false),
            listOf(
                "\n![[Masa]]" in embedded,
                "[[Salsa]]" in text,
                "![[Salsa]]" in text
            )
        )
    }

    @Test
    fun `enter after a fence opens its dialog, and saving it empty closes the block`() = runPieceTest {
        val contents = listOf("```kotlin", "```query").map { fence ->
            write("One\n\n$fence\nTwo", fence)
            send(EditorIntent.OnLineComplete)
            val content = viewModel.state.value.pieceDraft
                ?.content
            content?.let { send(EditorIntent.OnPieceSave(it)) }
            content to text
        }

        assertEquals(
            listOf(
                PieceContent.Code(language = "kotlin", text = "") to
                    "One\n\n```kotlin\n\n```\nTwo",
                PieceContent.Query(text = FormatActions.QUERY_TEXT) to
                    "One\n\n```query\n${FormatActions.QUERY_TEXT}\n```\nTwo"
            ),
            contents
        )
    }

    @Test
    fun `enter after a table's header or a video's address writes the table or the video`() = runPieceTest {
        val written = listOf("| a | b |", VIDEO).map { line ->
            write("One\n$line\nTwo", line)
            send(EditorIntent.OnLineComplete)
            text to text.substring(viewModel.buffer.selection.end)
        }

        val row = " |  |\n\nTwo"

        assertEquals(
            listOf("One\n\n| a | b |\n| --- | --- |\n| $row" to row, "One\n\n![]($VIDEO)\n\nTwo" to "\nTwo"),
            written
        )
    }

    private fun write(note: String, cursorAfter: String) = viewModel.buffer.edit {
        replace(0, length, note)
        selection = TextRange(note.indexOf(string = cursorAfter) + cursorAfter.length)
    }

    private fun placeCursor(text: String) = viewModel.buffer.edit {
        selection = TextRange(BODY.indexOf(text))
    }

    private fun noteLink(name: String) = FormatAction.NoteLink(
        name,
        RelativePath("$name.md"),
        NOTE
    )

    private fun rangeOf(piece: String): IntRange {
        val start = text.indexOf(piece)
        return start until start + piece.length
    }

    private fun select(range: IntRange) = viewModel.buffer.edit {
        selection = TextRange(range.first, range.last + 1)
    }

    private fun TestScope.send(intent: EditorIntent) = sendAndSettle(viewModel, intent, SETTLE_MILLIS)

    private fun runPieceTest(body: suspend TestScope.() -> Unit) = runViewModelTest(::viewModel) {
        send(EditorIntent.OnOpen(NOTE))
        body()
    }

    private companion object {
        const val CODE = "```kotlin\nval a = 1\n```"
        const val FILE = "![[photo.png]]"
        const val LINK = "[a site](https://example.com)"
        const val QUERY = "```query\ncolumns: [tags]\n```"
        const val BODY = "See $LINK\n\n$CODE\n\n$QUERY\n\n$FILE\nEnd"
        const val VIDEO = "https://youtu.be/abcdefghijk"
        const val SETTLE_MILLIS = 2_000L
        val NOTE = RelativePath("Note.md")
    }
}
