package app.notekea.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.viewModelScope
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.domain.PieceText
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PickerPurpose
import app.notekea.editor.presentation.toolbar.FormatActions
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Code, queries, links and files changed by a button or a menu, over real use cases and fakes. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorPiecesTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(dispatcher = testDispatcher)
    private val viewModel by lazy { fixture.create() }

    private val text: String get() = viewModel.buffer.text.toString()

    @BeforeTest
    fun setUp() {
        fixture.store.texts[NOTE] = BODY
        fixture.scanner.addNote(file = file(path = NOTE.value))
        fixture.operations.existing += NOTE
    }

    @Test
    fun `the edit button opens each piece without its marks`() = runPieceTest {
        val contents = listOf(CODE, QUERY, LINK).map { piece ->
            send(intent = EditorIntent.OnPieceEdit(range = rangeOf(piece = piece)))
            viewModel.state.value.pieceDraft?.content
        }

        assertEquals(
            expected = listOf(
                PieceContent.Code(language = "kotlin", text = "val a = 1"),
                PieceContent.Query(text = "columns: [tags]"),
                PieceContent.Link(text = "a site", address = "https://example.com", isNote = false)
            ),
            actual = contents
        )
    }

    @Test
    fun `what the dialog saves takes the piece's place in the note, and is saved`() = runPieceTest {
        send(intent = EditorIntent.OnPieceEdit(range = rangeOf(piece = QUERY)))
        send(intent = EditorIntent.OnPieceSave(content = PieceContent.Query(text = "sort: title")))

        assertEquals(
            expected = BODY.replace("columns: [tags]", "sort: title") to null,
            actual = fixture.store.texts[NOTE] to viewModel.state.value.pieceDraft
        )
    }

    @Test
    fun `a piece changed under its open dialog is not overwritten`() = runPieceTest {
        send(intent = EditorIntent.OnPieceEdit(range = rangeOf(piece = LINK)))
        viewModel.buffer.edit { replace(start = 0, end = 0, text = "New ") }
        send(intent = EditorIntent.OnPieceSave(content = PieceContent.Link("b", "c", false)))
        assertEquals(expected = "New $BODY", actual = text)
    }

    @Test
    fun `a removed link leaves its text`() = runPieceTest {
        send(intent = EditorIntent.OnPieceEdit(range = rangeOf(piece = LINK)))
        send(intent = EditorIntent.OnLinkRemove)

        assertEquals(
            expected = BODY.replace(oldValue = LINK, newValue = "a site"),
            actual = text
        )
    }

    @Test
    fun `a link's note is chosen in the search, and its text is kept`() = runPieceTest {
        val found = listOf("Arepas", "C# notes").map { name ->
            send(intent = EditorIntent.OnPieceEdit(range = rangeOf(piece = LINK)))
            val typed = PieceContent.Link(text = "the dish", address = "Wrong", isNote = true)
            send(intent = EditorIntent.OnLinkNotePick(link = typed))
            val isPicking = viewModel.state.value.pickerPurpose == PickerPurpose.PIECE_LINK
            send(intent = EditorIntent.OnNotePicked(link = noteLink(name = name)))
            val draft = checkNotNull(value = viewModel.state.value.pieceDraft)
            val isStillPicking = viewModel.state.value.pickerPurpose == PickerPurpose.PIECE_LINK
            send(intent = EditorIntent.OnPieceClose)
            Triple(isPicking, isStillPicking, PieceText.write(content = draft.content))
        }

        assertEquals(
            expected = listOf(
                Triple(true, false, "[[Arepas|the dish]]"),
                Triple(true, false, "[the dish](C%23%20notes.md)")
            ) to BODY,
            actual = found to text
        )
    }

    @Test
    fun `a search left with no note chosen gives the dialog back as it was`() = runPieceTest {
        send(intent = EditorIntent.OnPieceEdit(range = rangeOf(piece = LINK)))
        val typed = PieceContent.Link(text = "the dish", address = "Arepas", isNote = true)
        send(intent = EditorIntent.OnLinkNotePick(link = typed))
        send(intent = EditorIntent.OnPickerDismissed)
        val draft = viewModel.state.value.pieceDraft
        val isPicking = viewModel.state.value.pickerPurpose == PickerPurpose.PIECE_LINK

        assertEquals(
            expected = typed to false,
            actual = draft?.content to isPicking
        )
    }

    @Test
    fun `a picture takes a width, and leaves the note alone, its file staying in the vault`() =
        runPieceTest {
            send(intent = EditorIntent.OnEmbedResize(range = rangeOf(piece = FILE), width = 200))
            val resized = text
            val range = rangeOf(piece = "![[photo.png|200]]")
            send(intent = EditorIntent.OnCardRemove(range = range))

            assertEquals(
                expected = listOf(
                    BODY.replace(oldValue = FILE, newValue = "![[photo.png|200]]"),
                    BODY.replace(oldValue = "$FILE\n", newValue = "")
                ),
                actual = listOf(resized, text)
            )
        }

    @Test
    fun `new code is written in its dialog, with the selection in it, and goes in the note once saved`() =
        runPieceTest {
            val selected = rangeOf(piece = "End")
            select(range = selected)
            val empty = PieceContent.Code(language = "python", text = "")
            send(intent = EditorIntent.OnPieceAdd(content = empty))
            val before = text to viewModel.state.value.pieceDraft?.content
            val code = PieceContent.Code(language = "python", text = "End = 1")
            send(intent = EditorIntent.OnPieceSave(content = code))

            assertEquals(
                expected = listOf(
                    BODY to PieceContent.Code(language = "python", text = "End"),
                    BODY.replace("End", "\n```python\nEnd = 1\n```\n\n")
                ),
                actual = listOf(before, text)
            )
        }

    @Test
    fun `a new web link takes the selected words, and goes in their place once saved`() =
        runPieceTest {
            select(range = rangeOf(piece = "End"))
            send(intent = EditorIntent.OnPieceAdd(content = FormatActions.NEW_WEB_LINK))
            val opened = viewModel.state.value.pieceDraft?.content
            val link = PieceContent.Link(text = "End", address = "https://a.org", isNote = false)
            send(intent = EditorIntent.OnPieceSave(content = link))

            assertEquals(
                expected = link.copy(address = "") to BODY.replace("End", "[End](https://a.org)"),
                actual = opened to text
            )
        }

    @Test
    fun `a new link to YouTube is its video, with the video's title when it has no text`() =
        runPieceTest {
            fixture.youTube.titles["abcdefghijk"] = "A video"
            viewModel.buffer.edit { selection = TextRange(index = length) }
            send(intent = EditorIntent.OnPieceAdd(content = FormatActions.NEW_WEB_LINK))
            val link = PieceContent.Link(text = "", address = VIDEO, isNote = false)
            send(intent = EditorIntent.OnPieceSave(content = link))

            assertEquals(
                expected = "![A video]($VIDEO)",
                actual = text.trim().lines().last()
            )
        }

    @Test
    fun `a video's new address takes the old one's place`() = runPieceTest {
        viewModel.buffer.edit { append("\n\n![Old](https://youtu.be/lmnopqrstuv)") }
        val range = rangeOf(piece = "![Old](https://youtu.be/lmnopqrstuv)")
        send(intent = EditorIntent.OnPieceEdit(range = range))
        val video = PieceContent.Title(title = "Old", address = VIDEO)
        send(intent = EditorIntent.OnPieceSave(content = video))

        assertEquals(
            expected = "$BODY\n\n![Old]($VIDEO)" to listOf("abcdefghijk"),
            actual = text to fixture.youTube.fetched
        )
    }

    @Test
    fun `new code does not take a selected card's Markdown as its text`() = runPieceTest {
        select(range = rangeOf(piece = FILE))
        val empty = PieceContent.Code(language = "", text = "")
        send(intent = EditorIntent.OnPieceAdd(content = empty))
        assertEquals(expected = empty, actual = viewModel.state.value.pieceDraft?.content)
    }

    // Each would have taken the card's place, and the file gone from the note.
    @Test
    fun `what the toolbar inserts with a card selected goes on a line under it`() = runPieceTest {
        select(range = rangeOf(piece = FILE))
        send(intent = EditorIntent.OnFormat(action = FormatAction.Bold(placeholder = "bold")))

        assertEquals(
            expected = BODY.replace(oldValue = FILE, newValue = "$FILE\n**bold**"),
            actual = text
        )
    }

    @Test
    fun `Embed a note shows the note looked for, and a link asked for later is a link`() =
        runPieceTest {
            placeCursor(text = "End")
            send(intent = EditorIntent.OnNoteEmbedRequest)
            send(intent = EditorIntent.OnNotePicked(link = noteLink(name = "Masa")))
            val embedded = text
            send(intent = EditorIntent.OnNoteEmbedRequest)
            send(intent = EditorIntent.OnPickerDismissed)
            send(intent = EditorIntent.OnNotePicked(link = noteLink(name = "Salsa")))

            assertEquals(
                expected = listOf(true, true, false),
                actual = listOf(
                    "\n![[Masa]]" in embedded,
                    "[[Salsa]]" in text,
                    "![[Salsa]]" in text
                )
            )
        }

    @Test
    fun `enter after a fence opens its dialog, and saving it empty closes the block`() =
        runPieceTest {
            val contents = listOf("```kotlin", "```query").map { fence ->
                write(note = "One\n\n$fence\nTwo", cursorAfter = fence)
                send(intent = EditorIntent.OnLineComplete)
                val content = viewModel.state.value.pieceDraft?.content
                content?.let { send(intent = EditorIntent.OnPieceSave(content = it)) }
                content to text
            }

            assertEquals(
                expected = listOf(
                    PieceContent.Code(language = "kotlin", text = "") to
                        "One\n\n```kotlin\n\n```\nTwo",
                    PieceContent.Query(text = FormatActions.QUERY_TEXT) to
                        "One\n\n```query\n${FormatActions.QUERY_TEXT}\n```\nTwo"
                ),
                actual = contents
            )
        }

    @Test
    fun `enter after a table's header or a video's address writes the table or the video`() =
        runPieceTest {
            val written = listOf("| a | b |", VIDEO).map { line ->
                write(note = "One\n$line\nTwo", cursorAfter = line)
                send(intent = EditorIntent.OnLineComplete)
                text to text.substring(startIndex = viewModel.buffer.selection.end)
            }

            val row = " |  |\n\nTwo"

            assertEquals(
                expected = listOf(
                    "One\n\n| a | b |\n| --- | --- |\n| $row" to row,
                    "One\n\n![]($VIDEO)\n\nTwo" to "\nTwo"
                ),
                actual = written
            )
        }

    private fun write(note: String, cursorAfter: String) = viewModel.buffer.edit {
        replace(start = 0, end = length, text = note)
        selection = TextRange(index = note.indexOf(string = cursorAfter) + cursorAfter.length)
    }

    private fun placeCursor(text: String) = viewModel.buffer.edit {
        selection = TextRange(index = BODY.indexOf(string = text))
    }

    private fun noteLink(name: String) = FormatAction.NoteLink(
        target = name,
        path = RelativePath(value = "$name.md"),
        source = NOTE
    )

    private fun rangeOf(piece: String): IntRange {
        val start = text.indexOf(string = piece)
        return start until start + piece.length
    }

    private fun select(range: IntRange) = viewModel.buffer.edit {
        selection = TextRange(
            start = range.first,
            end = range.last + 1
        )
    }

    /** Sends [intent], then lets the edits reach the ViewModel and its saves reach the disk. */
    private fun TestScope.send(intent: EditorIntent) {
        viewModel.onIntent(intent = intent)
        runCurrent()
        Snapshot.sendApplyNotifications()
        advanceTimeBy(delayTimeMillis = SETTLE_MILLIS)
        runCurrent()
    }

    private fun runPieceTest(body: suspend TestScope.() -> Unit) = runTest(
        context = testDispatcher
    ) {
        try {
            send(intent = EditorIntent.OnOpen(path = NOTE))
            body()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    private companion object {
        const val CODE = "```kotlin\nval a = 1\n```"
        const val FILE = "![[photo.png]]"
        const val LINK = "[a site](https://example.com)"
        const val QUERY = "```query\ncolumns: [tags]\n```"
        const val BODY = "See $LINK\n\n$CODE\n\n$QUERY\n\n$FILE\nEnd"
        const val VIDEO = "https://youtu.be/abcdefghijk"
        const val SETTLE_MILLIS = 2_000L
        val NOTE = RelativePath(value = "Note.md")
    }
}
