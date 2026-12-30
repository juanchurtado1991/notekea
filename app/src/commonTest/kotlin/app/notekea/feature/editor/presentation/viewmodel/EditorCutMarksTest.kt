package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.feature.editor.domain.editing.FormatAction
import app.notekea.feature.editor.presentation.model.EditorIntent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

/** `<` and `>` are the ends of a selection that cuts a format or a link, whose marks the person cannot see. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorCutMarksTest : EditorViewModelTestBase() {
    @Test
    fun `text pasted with the keyboard over cut formats and links leaves no loose mark`() =
        runViewModelTest(::viewModel) {
            assertEquals(
                listOf(
                    "See new here.",
                    "See new here.",
                    "See new now.",
                    "See **bnew** here.",
                    "- [ ] new"
                ),
                listOf(
                    pasted("See **<bold** words> here."),
                    pasted("See [<docs](https://a.b) for> here."),
                    pasted("See [<docs>](https://a.b) now."),
                    pasted("See **b<old** words> here."),
                    pasted("- [ ] <[[Note]] now>")
                )
            )
        }

    @Test
    fun `a format put on a selection that cuts another holds the other whole`() = runViewModelTest(::viewModel) {
        assertEquals(
            listOf("See ==**bold** words== here.", "See ==one [docs](https://a.b)== here.", "See **==bold==** here."),
            listOf(
                formatted("See **b<old** words> here."),
                formatted("See <one [do>cs](https://a.b) here."),
                formatted("See **<bold>** here.")
            )
        )
    }

    @Test
    fun `a tag or a web link in place of a selection that cuts a format leaves its marks whole`() =
        runViewModelTest(::viewModel) {
            val link = FormatAction.WebLink("[a](https://a.b)")

            assertEquals(
                listOf("See **b[a](https://a.b)** here.", "See #meal **old** here."),
                listOf(
                    formatted("See **b<old** words> here.", link),
                    formatted("See <one **b>old** here.", FormatAction.Tag("meal"))
                )
            )
        }

    private fun TestScope.pasted(note: String): String {
        fixture.clipboard.text = "new"
        return after(note, EditorIntent.OnPaste)
    }

    private fun TestScope.formatted(
        note: String,
        action: FormatAction = FormatAction.Wrap(MarkdownSyntax.HIGHLIGHT, "text")
    ): String = after(note, EditorIntent.OnFormat(action))

    private fun TestScope.after(note: String, intent: EditorIntent): String {
        val start = note.indexOf('<')
        val end = note.lastIndexOf('>') - 1
        putOnDisk(TASKS, note.removeRange(end + 1, end + 2).removeRange(start, start + 1))
        open(WELCOME)
        open(TASKS)
        viewModel.buffer.edit { selection = TextRange(start, end) }
        viewModel.onIntent(intent)
        runCurrent()
        return viewModel.buffer.text.toString()
    }
}
