package app.notekea.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/** Text pasted with the shortcut, which the text field's own rules never see. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorPasteTest : EditorViewModelTestBase() {
    @Test
    fun `text pasted in a table's cell keeps the row whole, as typing it would`() = runViewModelTest(::viewModel) {
        putOnDisk(TASKS, TABLE)

        open(TASKS)
        fixture.clipboard.text = "one\r\ntwo | three"

        viewModel.buffer.edit { selection = TextRange(TABLE.indexOf(string = "x") + 1) }

        viewModel.onIntent(EditorIntent.OnPaste)
        runCurrent()

        assertEquals(
            "| A |\n| --- |\n| xone two \\| three |\n",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `text pasted outside a table keeps its line breaks and pipes`() = runViewModelTest(::viewModel) {
        open(WELCOME)
        fixture.clipboard.text = "one\ntwo | three"

        viewModel.buffer.edit { selection = TextRange(length) }

        viewModel.onIntent(EditorIntent.OnPaste)
        runCurrent()

        assertEquals(
            "# Welcome\none\ntwo | three",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `lines pasted after a pipe that is no table's stay as they were copied`() = runViewModelTest(::viewModel) {
        val typed = "| grep foo"

        assertEquals(typed + LINES, pastedAfter("foo", typed))
    }

    @Test
    fun `in Source a table and a code block are text, and lines pasted in them stay lines`() =
        runViewModelTest(::viewModel) {
            val command = "```\ncat log\n| grep foo\n```\n"
            val toSource = { viewModel.onIntent(EditorIntent.OnSourceModeToggle) }

            assertEquals(
                listOf(TABLE.replace("| x", "| x$LINES"), command.replace("foo", "foo$LINES")),
                listOf(pastedAfter("| x", TABLE, toSource), pastedAfter("foo", command, toSource))
            )
        }

    private fun TestScope.pastedAfter(place: String, text: String, onOpen: () -> Unit = {}): String {
        putOnDisk(TASKS, text)
        open(WELCOME)
        open(TASKS)
        onOpen()
        fixture.clipboard.text = LINES
        viewModel.buffer.edit { selection = TextRange(text.indexOf(place) + place.length) }
        viewModel.onIntent(EditorIntent.OnPaste)
        runCurrent()
        return viewModel.buffer.text.toString()
    }

    // The code review of 2026-12-11: the title went into the first copy of the embed, one whose title never came.
    @Test
    fun `a pasted YouTube link's title goes into its own embed, not an earlier untitled one`() =
        runViewModelTest(::viewModel) {
            putOnDisk(TASKS, "$UNTITLED\n\nIntro\n")
            fixture.youTube.titles[VIDEO] = "Arepas"

            open(TASKS)
            fixture.clipboard.text = "https://youtu.be/$VIDEO"
            viewModel.buffer.edit { selection = TextRange(length) }

            viewModel.onIntent(EditorIntent.OnPaste)
            runCurrent()

            val text = viewModel.buffer.text.toString()

            assertEquals(
                true to true,
                text.startsWith(prefix = UNTITLED) to
                    text.contains("![Arepas](https://youtu.be/$VIDEO)")
            )
        }

    private companion object {
        const val LINES = "one\ntwo | three"
        const val TABLE = "| A |\n| --- |\n| x |\n"
        const val VIDEO = "dQw4w9WgXcQ"
        const val UNTITLED = "![](https://youtu.be/$VIDEO)"
    }
}
