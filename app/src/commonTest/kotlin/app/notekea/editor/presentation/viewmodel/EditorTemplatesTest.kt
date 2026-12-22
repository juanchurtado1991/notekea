package app.notekea.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.viewModelScope
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.presentation.effectsOf
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A template inserted in the open note, over real use cases and fakes. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorTemplatesTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(testDispatcher)
    private val viewModel by lazy { fixture.create() }

    @BeforeTest
    fun setUp() {
        putOnDisk(AREPAS, AREPAS_TEXT)

        putOnDisk(EMPTY, "")

        putOnDisk(
            TEMPLATE,
            "---\ntags: [meal]\nsource: Grandma\n---\n## Notes for {{title}}, {{date}}\n"
        )
    }

    @Test
    fun `the template goes in at the cursor with its properties saved`() = runTemplateTest {
        open(AREPAS)
        val effects = effectsOf(viewModel)

        viewModel.buffer.edit { selection = TextRange(AREPAS_BODY.length) }

        send(EditorIntent.OnTemplateRequest)

        // The picker takes the keyboard, which moves the text field's selection: the template still goes where it
        // was.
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
    fun `an empty note becomes the template whole, its properties included`() = runTemplateTest {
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
    fun `a template that cannot be read says so and leaves the note as it was`() = runTemplateTest {
        open(AREPAS)
        val missing = RelativePath("Templates/Gone.md")

        send(EditorIntent.OnTemplateRequest)
        send(EditorIntent.OnTemplateInsert(missing))

        assertEquals(
            NotesError.EntryMissing(path = missing.value) to AREPAS_BODY,
            viewModel.state.value.actionError to viewModel.buffer.text.toString()
        )
    }

    private fun TestScope.open(path: RelativePath) {
        send(EditorIntent.OnOpen(path))
    }

    /** Sends [intent], then lets the edits reach the ViewModel and its saves reach the disk. */
    private fun TestScope.send(intent: EditorIntent) {
        viewModel.onIntent(intent)
        runCurrent()
        Snapshot.sendApplyNotifications()
        advanceTimeBy(SETTLE_MILLIS)
        runCurrent()
    }

    private fun putOnDisk(path: RelativePath, text: String) {
        fixture.store.texts[path] = text
        fixture.scanner.addNote(file(path.value))
        fixture.operations.existing += path
    }

    private fun runTemplateTest(body: suspend TestScope.() -> Unit) = runTest(
        testDispatcher
    ) {
        try {
            body()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    companion object {
        private const val AREPAS_BODY = "# Arepas\n\nMix.\n"
        private const val AREPAS_TEXT = "---\ntags: [recipe]\n---\n$AREPAS_BODY"
        private const val SETTLE_MILLIS = 400L
        private val AREPAS = RelativePath("Recipes/Arepas.md")
        private val EMPTY = RelativePath("Meeting.md")
        private val TEMPLATE = RelativePath("Templates/Recipe notes.md")
    }
}
