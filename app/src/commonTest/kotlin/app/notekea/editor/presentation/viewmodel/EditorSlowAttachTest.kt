package app.notekea.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the person writes and selects while a file is copied in is theirs: its embed goes where it was asked for. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorSlowAttachTest : EditorViewModelTestBase() {
    private val copied = CompletableDeferred<Unit>()

    @Test
    fun `a dropped file goes where it was dropped, never over what is selected when it ends`() =
        runViewModelTest(::viewModel) {
            openWith("One\n\nTwo\n\nThree\n", "One")
            drop()

            writeAt("Two", " and more")
            select("Three")
            end()

            assertEquals(
                "One\n\n![[recipe.pdf]]\n\nTwo and more\n\nThree\n" to "Three",
                viewModel.buffer.text.toString() to selected()
            )
        }

    @Test
    fun `a file goes under the text written where it was asked for, and the cursor stays in it`() =
        runViewModelTest(::viewModel) {
            openWith("Hello wor\n\nEnd\n", "Hello wor")
            pick()

            writeAt("Hello wor", "ld, li")
            end()
            viewModel.buffer.edit { replace(selection.min, selection.max, "ke this") }

            assertEquals(
                "Hello world, like this\n\n![[recipe.pdf]]\n\nEnd\n",
                viewModel.buffer.text.toString()
            )
        }

    @Test
    fun `words selected for a picked file stay once they were written over`() = runViewModelTest(::viewModel) {
        openWith("Before the plate after\n", "")
        select("the plate")
        pick()

        select("plate")
        viewModel.buffer.edit { replace(selection.min, selection.max, "dish") }
        end()

        assertEquals(
            "Before the dish after\n\n![[recipe.pdf]]\n\n",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `words selected for a file are replaced by it when they are still there`() = runViewModelTest(::viewModel) {
        openWith("One\n\nhere\n\nThree\n", "")
        select("here")
        drop()

        writeAt("One", " more")
        end()

        assertEquals(
            "One more\n\n![[recipe.pdf]]\n\nThree\n",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `text written above a missing file while another is picked leaves it to be replaced`() =
        runViewModelTest(::viewModel) {
            openWith("One\n\n![[gone.png]]\n", "One")
            settleEditor()
            fixture.attachmentStore.copied = copied
            fixture.picker.picked = OUTSIDE

            val embed = viewModel.state.value.attachments
                .single()
                .embed

            viewModel.onIntent(EditorIntent.OnAttachmentLocate(embed))
            runCurrent()
            writeAt("One", " more")
            end()

            assertEquals("One more\n\n![[recipe.pdf]]\n", viewModel.buffer.text.toString())
        }

    @Test
    fun `the file put in a missing one's place keeps its caption and its width`() = runViewModelTest(::viewModel) {
        locateIn("One\n\n![[gone.png|The dough|300]]\n")
        assertEquals("One\n\n![[recipe.pdf|The dough|300]]\n", viewModel.buffer.text.toString())
    }

    @Test
    fun `the file put in a missing one's place keeps the columns of its row`() = runViewModelTest(::viewModel) {
        val table = "One\n\n| Photo |\n| --- |\n| ![[gone.png\\|The dough\\|300]] |\n"
        locateIn(table)
        assertEquals(table.replace("gone.png", "recipe.pdf"), viewModel.buffer.text.toString())
    }

    @Test
    fun `a missing file is replaced though its note was left and opened again while another was copied`() =
        runViewModelTest(::viewModel) {
            putOnDisk(OTHER, "Other\n")
            openWith("One\n\n![[gone.png]]\n", "One")
            fixture.attachmentStore.copied = copied
            fixture.picker.picked = OUTSIDE

            val embed = viewModel.state.value.attachments
                .single()
                .embed

            viewModel.onIntent(EditorIntent.OnAttachmentLocate(embed))
            runCurrent()
            open(OTHER)
            open(NOTE)
            end()

            assertEquals("One\n\n![[recipe.pdf]]\n", viewModel.buffer.text.toString())
        }

    private fun TestScope.locateIn(text: String) {
        openWith(text, "One")
        fixture.picker.picked = OUTSIDE

        val embed = viewModel.state.value.attachments
            .single()
            .embed

        viewModel.onIntent(EditorIntent.OnAttachmentLocate(embed))
        settleEditor()
    }

    private fun TestScope.openWith(text: String, cursorAfter: String) {
        fixture.attachmentStore.outside[OUTSIDE] = byteArrayOf(1)
        putOnDisk(NOTE, text)
        open(NOTE)
        viewModel.buffer.edit { selection = TextRange(text.indexOf(cursorAfter) + cursorAfter.length) }
        settleEditor()
    }

    private fun TestScope.drop() {
        fixture.attachmentStore.copied = copied
        viewModel.onIntent(EditorIntent.OnFilesDrop(listOf(OUTSIDE)))
        runCurrent()
    }

    private fun TestScope.pick() {
        fixture.attachmentStore.copied = copied
        fixture.picker.picked = OUTSIDE
        viewModel.onIntent(EditorIntent.OnAttachmentPick)
        runCurrent()
    }

    private fun TestScope.end() {
        copied.complete(Unit)
        settleEditor()
    }

    private fun TestScope.writeAt(after: String, typed: String) {
        select(after)

        typed.forEach { char ->
            viewModel.buffer.edit {
                selection = TextRange(selection.max)
                replace(selection.max, selection.max, char.toString())
            }

            settleEditor(1)
        }
    }

    private fun select(words: String) = viewModel.buffer.edit {
        val start = asCharSequence().indexOf(words)
        selection = TextRange(start, start + words.length)
    }

    private fun selected(): String = viewModel.buffer.selection.let {
        viewModel.buffer.text.substring(it.min, it.max)
    }

    private companion object {
        const val OUTSIDE = "/home/ana/Downloads/recipe.pdf"
        val NOTE = RelativePath("Slow.md")
        val OTHER = RelativePath("Other.md")
    }
}
