package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.CommitTextCommand
import androidx.compose.ui.text.input.EditCommand
import androidx.compose.ui.text.input.SetComposingTextCommand
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.editor.presentation.markdown.ShownMarks
import app.notekea.feature.editor.presentation.markdown.ShownText
import app.notekea.feature.editor.presentation.markdown.ShownTextBuilder
import app.notekea.feature.editor.presentation.model.EditorState
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.awaitCancellation

/** `<` and `>` are the ends of the selection, `|` the cursor after. */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
class EditorTypeOverMarksTest {
    private val buffer = TextFieldState()
    private var request: PlatformTextInputMethodRequest? = null

    @Test
    fun `letters typed one by one over a selection with hidden marks stay in order, where it was`() = onEditor {
        val cases = listOf(
            "See <[docs](https://a.b)> for more." to "See new| for more.",
            "See [<docs>](https://a.b) for more." to "See new| for more.",
            "See <[[Note]]> here." to "See new| here.",
            "See <[[Recipes/Masa|the dough]]> here." to "See new| here.",
            "See <**bold** words> here." to "See new| here.",
            "See **<bold** words> here." to "See new| here.",
            "See <*italic* words> here." to "See new| here.",
            "See <`code` words> here." to "See new| here.",
            "See <==lit== words> here." to "See new| here.",
            "See <~~old~~ words> here." to "See new| here.",
            "See <**bold**> here." to "See **new|** here.",
            "See **b<ol>d** here." to "See **bnew|d** here.",
            "See **bo<ld** wor>ds here." to "See **bonew|**ds here.",
            "See wor<ds **bo>ld** here." to "See wornew|**ld** here.",
            "<# Title **bold**>\n\nEnd" to "new|\n\nEnd",
            "# <Title **bold**>\n\nEnd" to "# new|\n\nEnd",
            "<- one\n- two>" to "new|",
            "- <**one** and\n- two> more" to "- new| more",
            "- [ ] <[[Note]] now>" to "- [ ] new|",
            "> <**one** and\n> two> more" to "> new| more",
            "One <**two**\n\n# Three> four" to "One new| four"
        )

        assertEquals(
            cases.map { it.second },
            cases.map { (note, _) ->
                select(note)
                "new".forEach { type(it.toString()) }
                marked()
            }
        )
    }

    @Test
    fun `lines pasted in a link go after it, or stay on its line when more of its text follows`() = onEditor {
        val cases = listOf(
            "See [flour <and>](https://a.b) now" to "See [flour ](https://a.b)two\nlines| now",
            "See [fl<ou>r](https://a.b) now" to "See [fltwo lines|r](https://a.b) now",
            "See [[No<te]] here> now" to "See [[No]]two\nlines| now",
            "See [<docs>](https://a.b) now" to "See two\nlines| now"
        )

        assertEquals(
            cases.map { it.second },
            cases.map { (note, _) ->
                select(note)
                type("two\nlines")
                marked()
            }
        )
    }

    @Test
    fun `a selection made backwards is typed over as one made forwards`() = onEditor {
        select("See <**bold** words> here.", isBackwards = true)
        "new".forEach { type(it.toString()) }
        assertEquals("See new| here.", marked())
    }

    @Test
    fun `text composed by an input method over hidden marks replaces the selection and then itself`() = onEditor {
        select("See <**bold** words> here.")
        listOf("n", "ni", "\u4F60").forEach { compose(SetComposingTextCommand(it, 1)) }
        compose(CommitTextCommand("\u4F60", 1))
        assertEquals("See \u4F60| here.", marked())
    }

    @Test
    fun `undo brings back what was typed over and redo what was typed`() = onEditor {
        val note = "See <**bold** words> here."
        select(note)
        "new".forEach { type(it.toString()) }
        val typed = buffer.text.toString()

        while (buffer.undoState.canUndo) buffer.undoState.undo()
        val undone = buffer.text.toString()
        while (buffer.undoState.canRedo) buffer.undoState.redo()

        assertEquals(
            listOf("See new here.", unmarked(note), "See new here."),
            listOf(typed, undone, buffer.text.toString())
        )
    }

    @Test
    fun `a selection in a table's cell with hidden marks is typed over in its cell`() = onEditor {
        select("| Name | Of |\n|---|---|\n| See <**bold** words> here | 1 |")
        "new".forEach { type(it.toString()) }
        assertEquals("| Name | Of |\n|---|---|\n| See new| here | 1 |", marked())
    }

    /**
     * The model knows only the text a person reads. Characters of formats are left out on both sides: a format whose
     * text now begins or ends with a space is no format in Markdown, and its marks are read as text. So are the
     * spaces that open a line, which belong to its list mark, and the line breaks, which inside a link are spaces.
     */
    @Test
    fun `any selection typed over, pasted over or deleted changes the text selected and none beside it`() = onEditor {
        val failures = (0 until SEEDS).mapNotNull { seed -> failureOf(seed) }

        assertTrue(failures.isEmpty(), "${failures.size} of $SEEDS:\n" + failures.take(MOST_SHOWN).joinToString("\n"))
    }

    private fun ComposeUiTest.failureOf(seed: Int): String? {
        val random = Random(seed)
        val note = NoteOfMarks(random).note()
        val ends = TextRange(random.nextInt(note.length + 1), random.nextInt(note.length + 1))
        val written = WRITTEN.random(random)

        val before = readingOf(note)
        val hasText = before.textBefore(ends.max) != before.textBefore(ends.min)

        put(note, ends)
        written.forEach { type(it) }
        // With no text selected, Delete takes the letter after the cursor.
        if (written.isEmpty() && hasText) press(Key.Delete)

        val after = readingOf(buffer.text.toString())
        val upToCursor = before.textBefore(ends.min) + written.joinToString("")
        val whole = upToCursor + before.textFrom(ends.max)
        val isRight = seen(after.textFrom(0)) == seen(whole) &&
            seen(after.textBefore(buffer.selection.end)) == seen(upToCursor)

        return "$seed: ${shown(note, ends)} + $written -> ${marked()}, not $whole".takeUnless { isRight }
    }

    private fun onEditor(test: ComposeUiTest.() -> Unit) = runComposeUiTest(testTimeout = TIMEOUT) {
        setContent {
            NotekeaTheme(false) {
                InterceptPlatformTextInput({ started, _ ->
                    request = started
                    awaitCancellation()
                }) {
                    EditorContent(
                        EditorState(RelativePath("Recipes/Arepas.md")),
                        buffer,
                        PreviewPlatformConventions.linux,
                        {}
                    )
                }
            }
        }

        field().requestFocus()
        test()
    }

    private fun ComposeUiTest.select(marked: String, isBackwards: Boolean = false) {
        val start = marked.indexOf('<')
        val end = marked.lastIndexOf('>') - 1
        put(unmarked(marked), if (isBackwards) TextRange(end, start) else TextRange(start, end))
    }

    private fun ComposeUiTest.put(note: String, selected: TextRange) {
        runOnIdle {
            buffer.edit {
                replace(0, length, note)
                selection = selected
            }
            buffer.undoState.clearHistory()
        }

        waitForIdle()
        field().requestFocus()
        waitForIdle()
    }

    private fun ComposeUiTest.type(text: String) {
        field().performTextInput(text)
        waitForIdle()
    }

    private fun ComposeUiTest.press(key: Key) {
        field().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun ComposeUiTest.compose(command: EditCommand) {
        runOnIdle { request?.onEditCommand?.invoke(listOf(command)) }
        waitForIdle()
    }

    private fun unmarked(marked: String): String =
        marked.removeRange(marked.lastIndexOf('>'), marked.lastIndexOf('>') + 1).replaceFirst("<", "")

    private fun marked(): String = buffer.text.toString().replaceRange(buffer.selection.min, buffer.selection.max, "|")

    private fun shown(note: String, ends: TextRange): String = note
        .replaceRange(ends.max, ends.max, ">")
        .replaceRange(ends.min, ends.min, "<")

    private fun readingOf(note: String): ShownText =
        ShownTextBuilder().of(note, TextRange(0, note.length), ShownMarks.HIDDEN)

    private fun seen(text: String): String = text.lines().joinToString(" ") { it.trimStart() }

    private fun ShownText.textBefore(offset: Int): String = read(0 until offset)

    private fun ShownText.textFrom(offset: Int): String = read(offset until source.length)

    private fun ShownText.read(range: IntRange): String =
        range.filterNot { isMark(it) || source[it] in FORMAT_MARKS }.joinToString("") { source[it].toString() }

    private fun ShownText.isMark(offset: Int): Boolean =
        elements.any { offset in it.opening || offset in it.closing } ||
            lineMarks.any { offset in it.start until it.end }

    private class NoteOfMarks(private val random: Random) {
        fun note(): String = List(random.nextInt(1, 4)) { OPENINGS.random(random) + line() }
            .joinToString(if (random.nextInt(4) == 0) "\n\n" else "\n")

        private fun line(): String = List(random.nextInt(1, 5)) {
            val word = WORDS.random(random)
            PIECES.random(random).replace("w", word)
        }.joinToString(" ")
    }

    private companion object {
        val TIMEOUT = 10.minutes
        const val SEEDS = 3_000
        const val MOST_SHOWN = 15
        const val FORMAT_MARKS = "*~=`"

        val WRITTEN = listOf(
            emptyList(),
            listOf("x"),
            listOf("n", "e", "w"),
            listOf("n", "e", " ", "w"),
            listOf("some text"),
            listOf("two\nlines")
        )
        val OPENINGS = listOf("", "", "# ", "## ", "- ", "  - ", "1. ", "- [ ] ", "- [x] ", "> ")
        val WORDS = listOf("corn", "flour and", "salt", "a", "two cups")

        val PIECES = listOf(
            "w",
            "w",
            "**w**",
            "*w*",
            "***w***",
            "~~w~~",
            "==w==",
            "`w`",
            "[w](https://a.b)",
            "[[Note]]",
            "[[Note|w]]",
            "**w *w* w**"
        )
    }
}
