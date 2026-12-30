package app.notekea.feature.editor.presentation.noteinfo

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalMoment
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.editor.domain.note.NoteStats
import app.notekea.feature.editor.domain.note.NoteTimes
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.PropertyIntent
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModels
import app.notekea.feature.editor.presentation.viewmodel.sendAndSettle
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope

@OptIn(ExperimentalCoroutinesApi::class)
class EditorNoteInfoTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(testDispatcher)
    private val viewModel by lazy { fixture.create() }

    @BeforeTest
    fun setUp() {
        fixture.putOnDisk(NOTE, TEXT)

        fixture.times.times[NOTE] = NoteTimes(
            Instant.parse("2026-10-12T09:30:00Z"),
            Instant.parse("2026-10-20T18:05:00Z")
        )
    }

    @Test
    fun `a note's words, links, tags and tasks are counted, its file's dates read, and a save makes it modified now`() =
        runViewModelTest(::viewModel) {
            send(EditorIntent.OnOpen(NOTE))
            val opened = viewModel.state.value.info

            send(PropertyIntent.OnValueChange("tags", PropertyValue.Items(listOf("recipe", "new"))))

            assertEquals(
                NoteInfo(
                    stats = NoteStats(6, 1, 2, 2, 1),
                    createdAt = moment(12, 9, 30),
                    modifiedAt = moment(20, 18, 5)
                ) to NoteInfo(
                    NoteStats(6, 1, 3, 2, 1),
                    moment(12, 9, 30),
                    moment(26, 14, 30, 5)
                ),
                opened to viewModel.state.value.info
            )
        }

    @Test
    fun `a note tagged as a deck in the properties form shows its cards as cards once saved`() =
        runViewModelTest(::viewModel) {
            send(EditorIntent.OnOpen(NOTE))
            val opened = viewModel.state.value.isDeck

            send(PropertyIntent.OnValueChange("tags", PropertyValue.Items(listOf("recipe", "flashcards"))))

            assertEquals(false to true, opened to viewModel.state.value.isDeck)
        }

    private fun moment(day: Int, hour: Int, minute: Int, second: Int = 0) = LocalMoment(
        CalendarDate(2026, 10, day),
        hour,
        minute,
        second
    )

    private fun TestScope.send(intent: EditorIntent) = sendAndSettle(viewModel, intent)

    companion object {
        private const val TEXT =
            "---\ntags: [recipe]\n---\n# Arepas\n\nSee [[Flour]] #breakfast\n\n- [x] Mix\n- [ ] Rest\n"
        private val NOTE = RelativePath("Recipes/Arepas.md")
    }
}
