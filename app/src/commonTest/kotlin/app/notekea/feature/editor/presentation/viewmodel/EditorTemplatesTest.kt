package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.core.ui.mvi.effectsOf
import app.notekea.feature.editor.domain.editing.FormatAction
import app.notekea.feature.editor.presentation.model.EditorEffect
import app.notekea.feature.editor.presentation.model.EditorIntent
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope

@OptIn(ExperimentalCoroutinesApi::class)
class EditorTemplatesTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(testDispatcher)
    private val viewModel by lazy { fixture.create() }

    @BeforeTest
    fun setUp() {
        fixture.putOnDisk(AREPAS, AREPAS_TEXT)

        fixture.putOnDisk(EMPTY, "")

        fixture.putOnDisk(TEMPLATE, "---\ntags: [meal]\nsource: Grandma\n---\n## Notes for {{title}}, {{date}}\n")
    }

    @Test
    fun `the template goes in at the cursor with its properties saved`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        val effects = effectsOf(viewModel)

        viewModel.buffer.edit { selection = TextRange(AREPAS_BODY.length) }

        send(EditorIntent.OnTemplateRequest)

        // The picker takes the keyboard, which moves the text field's selection.
        viewModel.buffer.edit { selection = TextRange(0) }

        send(EditorIntent.OnTemplateInsert(TEMPLATE))

        val body = "# Arepas\n\nMix.\n## Notes for Arepas, 2026-10-26\n"

        assertEquals(
            listOf(
                body,
                TextRange(body.length),
                "---\ntags:\n  - recipe\n  - meal\nsource: Grandma\n---\n$body",
                listOf(EditorEffect.RequestTemplate, EditorEffect.FocusText)
            ),
            listOf(
                viewModel.buffer.text.toString(),
                viewModel.buffer.selection,
                fixture.store.texts[AREPAS],
                effects.toList()
            )
        )
    }

    @Test
    fun `an empty note becomes the template whole, its properties included`() = runViewModelTest(::viewModel) {
        open(EMPTY)

        send(EditorIntent.OnTemplateRequest)
        send(EditorIntent.OnTemplateInsert(TEMPLATE))

        assertEquals(
            "## Notes for Meeting, 2026-10-26\n" to
                "---\ntags: [meal]\nsource: Grandma\n---\n## Notes for Meeting, 2026-10-26\n",
            viewModel.buffer.text.toString() to fixture.store.texts[EMPTY]
        )
    }

    @Test
    fun `a template inserted while a conflict waits keeps its text and its properties for Keep mine`() =
        runViewModelTest(::viewModel) {
            open(EMPTY)
            fixture.store.texts[EMPTY] = "Outside\n"
            viewModel.buffer.edit { append(" ") }
            sendAndSettle(viewModel, EditorIntent.OnSaveShortcut)
            val isAsking = viewModel.state.value.hasConflict

            send(EditorIntent.OnTemplateRequest)
            send(EditorIntent.OnTemplateInsert(TEMPLATE))
            send(EditorIntent.OnKeepMine)

            assertEquals(
                true to "---\ntags: [meal]\nsource: Grandma\n---\n## Notes for Meeting, 2026-10-26\n",
                isAsking to fixture.store.texts[EMPTY]
            )
        }

    @Test
    fun `a template that cannot be read says so and leaves the note as it was`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        val missing = RelativePath("Templates/Gone.md")

        send(EditorIntent.OnTemplateRequest)
        send(EditorIntent.OnTemplateInsert(missing))

        assertEquals(
            NotesError.EntryMissing(path = missing.value) to AREPAS_BODY,
            viewModel.state.value.actionError to viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `after a template not read, the next format goes where the cursor is`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        viewModel.buffer.edit { selection = TextRange(2, 8) }
        send(EditorIntent.OnTemplateRequest)
        send(EditorIntent.OnTemplateInsert(RelativePath("Templates/Gone.md")))

        val start = AREPAS_BODY.indexOf("Mix")
        viewModel.buffer.edit { selection = TextRange(start, start + 3) }
        send(EditorIntent.OnFormat(FormatAction.Wrap("**", "bold")))

        assertEquals("# Arepas\n\n**Mix**.\n", viewModel.buffer.text.toString())
    }

    private fun TestScope.open(path: RelativePath) {
        send(EditorIntent.OnOpen(path))
    }

    private fun TestScope.send(intent: EditorIntent) = sendAndSettle(viewModel, intent)

    companion object {
        private const val AREPAS_BODY = "# Arepas\n\nMix.\n"
        private const val AREPAS_TEXT = "---\ntags: [recipe]\n---\n$AREPAS_BODY"
        private val AREPAS = RelativePath("Recipes/Arepas.md")
        private val EMPTY = RelativePath("Meeting.md")
        private val TEMPLATE = RelativePath("Templates/Recipe notes.md")
    }
}
