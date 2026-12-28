package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.DayNeighbors
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.core.presentation.effectsOf
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days

@OptIn(ExperimentalCoroutinesApi::class)
class VaultTreeNavigationTest : VaultTreeViewModelTestBase() {
    @Test
    fun `a bookmark follows a rename in the tree or the editor, and goes with a deleted entry`() =
        runTest(testDispatcher) {
            val viewModel = startedViewModel()

            listOf(WELCOME, ROADMAP).forEach {
                viewModel.onIntent(BookmarkIntent.OnToggle(path(it)))
            }

            rename(viewModel, PROJECTS, "Plans")

            viewModel.onIntent(
                VaultTreeIntent.OnEntryRenamed(
                    path(WELCOME),
                    path("Start here.md")
                )
            )

            val renamed = viewModel.state.value.bookmarks.paths
            viewModel.onIntent(VaultTreeIntent.OnDeleteRequest(path("Plans")))
            viewModel.onIntent(VaultTreeIntent.OnDeleteConfirm)
            advanceUntilIdle()

            assertEquals(
                listOf("Start here.md", "Plans/Roadmap.md").map(::path) to
                    listOf(path("Start here.md")),
                renamed to bookmarkStore.saved.getValue(VAULT).paths
            )
        }

    @Test
    fun `a clicked bookmark is selected in the tree with its folders open and opens in a tab`() =
        runTest(testDispatcher) {
            val viewModel = startedViewModel()
            val effects = effectsOf(viewModel)

            viewModel.onIntent(BookmarkIntent.OnClick(path(ROADMAP)))
            advanceUntilIdle()
            runCurrent()

            assertEquals(
                Triple(
                    path(ROADMAP),
                    true,
                    listOf<VaultTreeEffect>(VaultTreeEffect.OpenEntry(path(ROADMAP)))
                ),
                Triple(
                    viewModel.state.value.selectedPath,
                    path(PROJECTS) in viewModel.state.value.preferences.expandedFolders,
                    effects.toList()
                )
            )
        }

    @Test
    fun `a clicked link selects its note and opens the folders above it`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()

        viewModel.onIntent(
            VaultTreeIntent.OnFollowLink(
                path(WELCOME),
                "roadmap",
                LinkKind.WIKI
            )
        )

        advanceUntilIdle()

        assertEquals(
            path(ROADMAP) to setOf(path(PROJECTS)),
            viewModel.state.value.selectedPath to viewModel.state.value.preferences.expandedFolders
        )
    }

    @Test
    fun `a note chosen in the quick switcher is selected with the folders above it open`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnRevealNote(path(ROADMAP)))
        advanceUntilIdle()

        assertEquals(
            path(ROADMAP) to setOf(path(PROJECTS)),
            viewModel.state.value.selectedPath to viewModel.state.value.preferences.expandedFolders
        )
    }

    @Test
    fun `a folder clicked in the status bar shows in a hidden sidebar, without opening a tab`() =
        runTest(testDispatcher) {
            val viewModel = startedViewModel()
            val effects = effectsOf(viewModel)

            viewModel.onIntent(VaultTreeIntent.OnSidebarToggle)
            runCurrent()

            viewModel.onIntent(VaultTreeIntent.OnRevealInTree(path(PROJECTS)))
            advanceUntilIdle()

            assertEquals(
                Triple<RelativePath?, Boolean, List<VaultTreeEffect>>(
                    path(PROJECTS),
                    false,
                    emptyList()
                ),
                Triple(
                    viewModel.state.value.selectedPath,
                    viewModel.state.value.preferences.isSidebarCollapsed,
                    effects.toList()
                )
            )
        }

    @Test
    fun `a wiki link to a missing note creates it at the root and selects it`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()

        viewModel.onIntent(
            VaultTreeIntent.OnFollowLink(
                path(WELCOME),
                "Ideas",
                LinkKind.WIKI
            )
        )

        advanceUntilIdle()

        assertEquals(
            path("Ideas.md") to true,
            viewModel.state.value.selectedPath to
                (path("Ideas.md") in viewModel.state.value.tree.notes)
        )
    }

    @Test
    fun `a markdown link to a missing file shows why nothing opened`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()

        viewModel.onIntent(
            VaultTreeIntent.OnFollowLink(
                path(WELCOME),
                "Missing.md",
                LinkKind.MARKDOWN_ENCODED
            )
        )

        advanceUntilIdle()

        assertEquals(
            NotesError.EntryMissing("Missing.md"),
            viewModel.state.value.actionError
        )
    }

    @Test
    fun `today creates today's daily note where the user is, selects it in its open folder, then opens it as it is`() =
        runTest(testDispatcher) {
            val viewModel = startedViewModel()

            viewModel.onIntent(VaultTreeIntent.OnTodayClick)
            advanceUntilIdle()
            val first = viewModel.state.value
            viewModel.onIntent(VaultTreeIntent.OnRowClick(path(WELCOME)))
            viewModel.onIntent(VaultTreeIntent.OnTodayClick)
            advanceUntilIdle()

            assertEquals(
                listOf(path(TODAY), true, path(TODAY), 1),
                listOf(
                    first.selectedPath,
                    path("journal") in first.preferences.expandedFolders,
                    viewModel.state.value.selectedPath,
                    operations.existing.count {
                        it == path(TODAY)
                    }
                )
            )
        }

    @Test
    fun `today reads the settings of days once, as each reading may list the vault`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        val before = vaultSettings.dailyReads

        viewModel.onIntent(VaultTreeIntent.OnTodayClick)
        advanceUntilIdle()

        assertEquals(1 to path(TODAY), vaultSettings.dailyReads - before to viewModel.state.value.selectedPath)
    }

    @Test
    fun `today asks before it makes a note beside one that may be today's, and makes it only when told to`() =
        runTest(testDispatcher) {
            val unclear = path("journal/27 X 2026.md")
            val days = (1..31).map { CalendarDate(2026, 10, it) }

            vaultSettings.dailyNotes = DailyNoteSettings.DEFAULT.copy(
                unclear = days.associateWith { listOf(unclear) }
            )

            val viewModel = startedViewModel()

            fun shown() = Triple(
                viewModel.state.value.unclearToday,
                path(TODAY) in operations.existing,
                viewModel.state.value.selectedPath == path(TODAY)
            )

            val steps = listOf(
                VaultTreeIntent.OnTodayClick,
                VaultTreeIntent.OnTodayCancel,
                VaultTreeIntent.OnTodayClick,
                VaultTreeIntent.OnTodayCreate
            ).map {
                viewModel.onIntent(it)
                advanceUntilIdle()
                shown()
            }

            val question = NotesError.DayUnclear(CalendarDate(2026, 10, 27), listOf(unclear))

            assertEquals(
                listOf(
                    Triple(question, false, false),
                    Triple(null, false, false),
                    Triple(question, false, false),
                    Triple(null, true, true)
                ),
                steps
            )
        }

    @Test
    fun `a new note told to be made after midnight is asked about again when the next day is in doubt too`() =
        runTest(testDispatcher) {
            val unclear = path("journal/27 X 2026.md")
            val today = CalendarDate(2026, 10, 27)
            val tomorrow = today.plusDays(1)

            vaultSettings.dailyNotes = DailyNoteSettings.DEFAULT.copy(
                unclear = listOf(today, tomorrow).associateWith { listOf(unclear) }
            )

            val viewModel = startedViewModel()
            viewModel.onIntent(VaultTreeIntent.OnTodayClick)
            advanceUntilIdle()
            val before = operations.existing.toSet()

            clock.currentTime += 1.days
            viewModel.onIntent(VaultTreeIntent.OnTodayCreate)
            advanceUntilIdle()

            assertEquals(
                NotesError.DayUnclear(tomorrow, listOf(unclear)) to before,
                viewModel.state.value.unclearToday to operations.existing.toSet()
            )
        }

    @Test
    fun `a selected daily note knows the closest daily notes on each side and steps to them, others have none`() =
        runTest(testDispatcher) {
            listOf("journal/2026-10-20.md", "journal/2026-10-22.md", TODAY, WELCOME).forEach {
                scanner.addNote(file(it))
            }

            val viewModel = startedViewModel()

            viewModel.onIntent(
                VaultTreeIntent.OnRowClick(path("journal/2026-10-22.md"))
            )

            val middle = viewModel.state.value.dayNeighbors

            viewModel.onIntent(VaultTreeIntent.OnDayStep(1))
            viewModel.onIntent(VaultTreeIntent.OnDayStep(1))
            val last = viewModel.state.value.selectedPath
            viewModel.onIntent(VaultTreeIntent.OnRowClick(path(WELCOME)))
            viewModel.onIntent(VaultTreeIntent.OnDayStep(-1))

            assertEquals(
                listOf(
                    DayNeighbors(
                        CalendarDate(2026, 10, 22),
                        path("journal/2026-10-20.md"),
                        path(TODAY)
                    ),
                    path(TODAY),
                    null,
                    path(WELCOME)
                ),
                listOf(
                    middle,
                    last,
                    viewModel.state.value.dayNeighbors,
                    viewModel.state.value.selectedPath
                )
            )
        }

    @Test
    fun `daily notes follow the folder and format of the vault's Obsidian settings`() = runTest(testDispatcher) {
        vaultSettings.dailyNotes = DailyNoteSettings(
            "Diary",
            "DD.MM.YYYY",
            null
        )

        listOf("Diary/25.10.2026.md", "journal/2026-10-22.md").forEach {
            scanner.addNote(file(it))
        }

        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnTodayClick)
        advanceUntilIdle()

        val state = viewModel.state.value

        assertEquals(
            listOf(
                path("Diary/27.10.2026.md"),
                path("Diary/25.10.2026.md"),
                "Diary"
            ),
            listOf(state.selectedPath, state.dayNeighbors?.previous, state.dailyFolder)
        )
    }

    @Test
    fun `templates are in the folder of the vault's Obsidian settings, or in Templates without them`() =
        runTest(testDispatcher) {
            val byDefault = startedViewModel().state.value.templatesFolder

            vaultSettings.templates = TemplateSettings.DEFAULT.copy("Work/Blueprints")

            assertEquals(
                "templates" to "Work/Blueprints",
                byDefault to startedViewModel().state.value.templatesFolder
            )
        }

    @Test
    fun `a file manager that cannot open shows a dismissible error`() = runTest(testDispatcher) {
        revealer.outcome = Outcome.Failure(NotesError.RevealFailed(WELCOME))
        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnRevealRequest(path(WELCOME)))
        advanceUntilIdle()
        val failed = viewModel.state.value.actionError
        viewModel.onIntent(VaultTreeIntent.OnErrorDismiss)

        assertEquals(
            NotesError.RevealFailed(path = WELCOME) to null,
            failed to viewModel.state.value.actionError
        )
    }
}
