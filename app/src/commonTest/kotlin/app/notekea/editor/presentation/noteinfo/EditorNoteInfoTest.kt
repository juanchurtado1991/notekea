package app.notekea.editor.presentation.noteinfo

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.viewModelScope
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.editor.domain.NoteStats
import app.notekea.editor.domain.NoteTimes
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.editor.presentation.viewmodel.EditorViewModels
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The side panel's Note info for the open note, counted over real use cases and fakes. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorNoteInfoTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(testDispatcher)
    private val viewModel by lazy { fixture.create() }

    @BeforeTest
    fun setUp() {
        fixture.store.texts[NOTE] = TEXT
        fixture.scanner.addNote(file(NOTE.value))
        fixture.operations.existing += NOTE

        fixture.times.times[NOTE] = NoteTimes(
            Instant.parse("2026-10-12T09:30:00Z"),
            Instant.parse("2026-10-20T18:05:00Z")
        )
    }

    @Test
    fun `a note's words, links, tags and tasks are counted, its file's dates read, and a save makes it modified now`() =
        runInfoTest {
            send(EditorIntent.OnOpen(NOTE))
            val opened = viewModel.state.value.info

            send(
                PropertyIntent.OnValueChange(
                    "tags",
                    PropertyValue.Items(listOf("recipe", "new"))
                )
            )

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
    fun `a note tagged as a deck in the properties form shows its cards as cards once saved`() = runInfoTest {
        send(EditorIntent.OnOpen(NOTE))
        val opened = viewModel.state.value.isDeck

        send(
            PropertyIntent.OnValueChange(
                "tags",
                PropertyValue.Items(listOf("recipe", "flashcards"))
            )
        )

        assertEquals(
            false to true,
            opened to viewModel.state.value.isDeck
        )
    }

    private fun moment(day: Int, hour: Int, minute: Int, second: Int = 0) = LocalMoment(
        CalendarDate(2026, 10, day),
        hour,
        minute,
        second
    )

    private fun TestScope.send(intent: EditorIntent) {
        viewModel.onIntent(intent)
        runCurrent()
        Snapshot.sendApplyNotifications()
        advanceTimeBy(SETTLE_MILLIS)
        runCurrent()
    }

    private fun runInfoTest(body: suspend TestScope.() -> Unit) = runTest(
        testDispatcher
    ) {
        try {
            body()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    companion object {
        private const val SETTLE_MILLIS = 400L
        private const val TEXT =
            "---\ntags: [recipe]\n---\n# Arepas\n\nSee [[Flour]] #breakfast\n\n- [x] Mix\n- [ ] Rest\n"
        private val NOTE = RelativePath("Recipes/Arepas.md")
    }
}
