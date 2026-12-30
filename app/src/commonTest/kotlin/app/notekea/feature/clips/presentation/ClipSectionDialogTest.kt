package app.notekea.feature.clips.presentation

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.FakeClock
import app.notekea.core.common.InlineDispatcher
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.FakeNoteScanner
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.files.WebSourcesFolder
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.preferences.domain.FakeWebUpdateLog
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.core.web.domain.FakePageBrowser
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.clips.domain.article.ArticleChange
import app.notekea.feature.clips.domain.article.FetchedPage
import app.notekea.feature.clips.domain.article.articleOf
import app.notekea.feature.clips.domain.clip.ClipWebPageUseCase
import app.notekea.feature.clips.domain.clip.WebClipWriter
import app.notekea.feature.clips.domain.section.ClipSectionUseCase
import app.notekea.feature.clips.domain.section.DescribeSectionUseCase
import app.notekea.feature.clips.domain.section.SupportCheck
import app.notekea.feature.clips.domain.section.findSectionWith
import app.notekea.feature.clips.domain.update.AutomaticWebUpdate
import app.notekea.feature.clips.domain.update.UpdateStep
import app.notekea.feature.clips.domain.update.UpdateWebSourcesUseCase
import app.notekea.feature.clips.domain.update.WebSourceNote
import app.notekea.feature.clips.domain.update.WebSourceNotes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ClipSectionDialogTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine().apply {
        readiness = Outcome.Failure(LlmError.NoModel)
    }
    private val store = FakeNoteContentStore()
    private val files = FakeNoteFileOperations()

    private var isOffline = false

    private val pages = mapOf(
        URL to "<a href=\"/docs/integrations/axiom\">Axiom</a><a href=\"/docs/integrations/datadog\">Datadog</a>",
        "https://x.com/docs/integrations/axiom" to "",
        "https://x.com/docs/integrations/datadog" to ""
    )

    private var onFetch: suspend (String) -> Unit = {}

    private val clip = ClipWebPageUseCase(
        { url ->
            onFetch(url)

            Outcome.Success(FetchedPage(url, pages[url].orEmpty()))
        },
        { page ->
            Outcome.Success(articleOf(page))
        },
        engine,
        SupportCheck(engine)
    )

    private val scanner = FakeNoteScanner()
    private val updateLog = FakeWebUpdateLog()

    private val default = InlineDispatcher()

    private val dispatchers = object : AppDispatchers by FakeAppDispatchers(testDispatcher) {
        override val default = this@ClipSectionDialogTest.default
    }

    private fun viewModel() = ClipViewModel(
        VAULT,
        clip,
        findSectionWith({ url ->
            onFetch(url)

            if (isOffline) {
                Outcome.Failure(PageProblem.OFFLINE)
            } else {
                Outcome.Success(FetchedPage(url, pages[url].orEmpty()))
            }
        }),
        ClipSectionUseCase(clip),
        DescribeSectionUseCase(engine),
        UpdateWebSourcesUseCase(
            WebSourceNotes(
                clip,
                findSectionWith({ url ->
                    Outcome.Success(FetchedPage(url, pages[url].orEmpty()))
                }),
                scanner,
                store,
                files
            )
        ),
        WebClipWriter(files, store),
        FakeLocalCalendar(),
        FakeClock(Instant.parse("2026-11-11T09:00:00Z")),
        // Never due, and its next look never comes in a test's time.
        AutomaticWebUpdate(
            FakeAppPreferencesStore(),
            updateLog,
            FakeClock(Instant.parse("2026-11-11T09:00:00Z")),
            FakeLocalCalendar(),
            Duration.INFINITE
        ),
        FakePageBrowser(),
        dispatchers
    )

    private fun kotlinx.coroutines.test.TestScope.asked(viewModel: ClipViewModel = viewModel()): ClipViewModel {
        viewModel.onIntent(ClipIntent.OnOpen)
        viewModel.onIntent(ClipIntent.OnUrlChange(URL))
        viewModel.onIntent(ClipIntent.OnClip)
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `a page that links pages under its path asks first, and writes nothing until answered`() =
        runTest(testDispatcher) {
            val state = asked().state.value.dialog

            assertEquals(
                listOf<Any?>(true, 2, PREFIX, emptyMap<Any, Any>()),
                listOf(
                    state.isAsking,
                    state.section?.urls?.size,
                    state.section?.prefix,
                    store.texts
                )
            )
        }

    @Test
    fun `only this page writes one note, the page and its links write a folder with the page as its index`() =
        runTest(testDispatcher) {
            asked().onIntent(ClipIntent.OnClipPage)
            advanceUntilIdle()

            val alone = store.texts.keys.map { it.value }

            store.texts.clear()
            files.existing.clear()
            asked().onIntent(ClipIntent.OnClipSection)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    listOf("web sources/Introduction.md"),
                    listOf(
                        "web sources/Introduction.md",
                        "web sources/introduction/Axiom.md",
                        "web sources/introduction/Datadog.md"
                    )
                ),
                listOf(
                    alone,
                    store.texts.keys
                        .map { it.value }
                        .sorted()
                )
            )
        }

    @Test
    fun `every note written says which article it keeps, so an update tells the person's words from it`() =
        runTest(testDispatcher) {
            asked().onIntent(ClipIntent.OnClipPage)
            advanceUntilIdle()
            asked().onIntent(ClipIntent.OnClipSection)
            advanceUntilIdle()

            assertEquals(
                List(4) { ArticleChange.NEW },
                store.texts.values.map { WebSourceNote.changeOf(it, "About a page that changed.") }
            )
        }

    @Test
    fun `a page clipped again, and its section, take the next name free as a new note does`() =
        runTest(testDispatcher) {
            asked().onIntent(ClipIntent.OnClipPage)
            advanceUntilIdle()
            asked().onIntent(ClipIntent.OnClipSection)
            advanceUntilIdle()

            assertEquals(
                setOf(
                    "web sources/Introduction.md",
                    "web sources/Introduction 1.md",
                    "web sources/introduction 1/Axiom.md",
                    "web sources/introduction 1/Datadog.md"
                ),
                store.texts.keys
                    .map { it.value }
                    .toSet()
            )
        }

    @Test
    fun `a note the vault refuses is said in the dialog, which stays open, and no empty note is left`() =
        runTest(testDispatcher) {
            val note = RelativePath("web sources/Introduction.md")
            val viewModel = asked()

            store.refused += note
            viewModel.onIntent(ClipIntent.OnClipPage)
            advanceUntilIdle()

            val state = viewModel.state.value.dialog

            assertEquals(
                listOf(true, true, false, false),
                listOf(
                    state.hasWriteFailed,
                    state.isOpen,
                    state.isBusy,
                    note in files.existing
                )
            )
        }

    @Test
    fun `a section clipped after a deeper clip failed keeps one level`() = runTest(testDispatcher) {
        val viewModel = asked()

        isOffline = true
        viewModel.onIntent(ClipIntent.OnClipDeep(3))
        advanceUntilIdle()
        isOffline = false
        asked(viewModel = viewModel).onIntent(ClipIntent.OnClipSection)
        advanceUntilIdle()

        val index = store.texts.getValue(RelativePath("web sources/Introduction.md"))

        assertEquals(false, "levels:" in index)
    }

    @Test
    fun `a section with a note the vault refuses is said in the dialog instead of opened`() = runTest(testDispatcher) {
        val viewModel = asked()

        store.refused += RelativePath("web sources/introduction/Axiom.md")
        viewModel.onIntent(ClipIntent.OnClipSection)
        advanceUntilIdle()

        val state = viewModel.state.value.dialog

        assertEquals(
            listOf(true, true, false),
            listOf(
                state.hasWriteFailed,
                state.isOpen,
                state.isBusy
            )
        )
    }

    @Test
    fun `an update that breaks is shown as failed in its dialog`() = runTest(testDispatcher) {
        val viewModel = viewModel()

        scanner.addNote(NoteFile(RelativePath("web sources/Old.md"), null, null))
        store.onRead = { error("The disk broke") }

        viewModel.onIntent(ClipIntent.OnUpdate(WebSourcesFolder.PATH, true))

        advanceUntilIdle()

        val state = viewModel.state.value.update

        assertEquals(ClipUpdateState(isShown = true, hasFailed = true), state)
    }

    @Test
    fun `an update tells the editors each note it rewrote`() = runTest(testDispatcher) {
        val note = RelativePath("web sources/Axiom.md")
        val viewModel = viewModel()
        val effects = mutableListOf<ClipEffect>()

        val collector = launch {
            viewModel.effects.collect { effects += it }
        }

        store.texts[note] = CLIPPED
        scanner.addNote(NoteFile(note, null, null))
        viewModel.onIntent(ClipIntent.OnUpdate(note))
        advanceUntilIdle()
        collector.cancel()

        assertEquals(listOf<ClipEffect>(ClipEffect.Rewritten(note)), effects)
    }

    @Test
    fun `only an update of every source counts as the vault's`() = runTest(testDispatcher) {
        val note = RelativePath("web sources/Axiom.md")
        val viewModel = viewModel()
        store.texts[note] = CLIPPED
        scanner.addNote(NoteFile(note, null, null))

        val marked = listOf(note, WebSourcesFolder.PATH).map { target ->
            viewModel.onIntent(ClipIntent.OnUpdate(target))
            advanceUntilIdle()
            updateLog.days.keys.toList()
        }

        assertEquals(listOf(emptyList(), listOf(VAULT)), marked)
    }

    @Test
    fun `an update of every source counts in a vault that writes its folder in capitals`() = runTest(testDispatcher) {
        val note = RelativePath("Web sources/Axiom.md")
        val viewModel = viewModel()
        store.texts[note] = CLIPPED
        scanner.addNote(NoteFile(note, null, null))

        viewModel.onIntent(ClipIntent.OnUpdate(note.folder))
        advanceUntilIdle()

        assertEquals(listOf(VAULT), updateLog.days.keys.toList())
    }

    @Test
    fun `an update stopped midway tells the editors the notes it had rewritten`() = runTest(testDispatcher) {
        val note = RelativePath("web sources/Axiom.md")
        val next = RelativePath("web sources/Datadog.md")
        val viewModel = viewModel()
        val effects = mutableListOf<ClipEffect>()

        val collector = launch {
            viewModel.effects.collect { effects += it }
        }

        store.texts[note] = CLIPPED
        store.texts[next] = CLIPPED.replace("axiom", "datadog")
        listOf(note, next).forEach { scanner.addNote(NoteFile(it, null, null)) }
        onFetch = { if ("datadog" in it) awaitCancellation() }

        viewModel.onIntent(ClipIntent.OnUpdate(WebSourcesFolder.PATH))
        advanceUntilIdle()
        viewModel.onIntent(ClipIntent.OnUpdateDismiss)
        advanceUntilIdle()
        collector.cancel()

        assertEquals(listOf<ClipEffect>(ClipEffect.Rewritten(note)), effects)
    }

    @Test
    fun `pages are read on the default dispatcher, never the window's`() = runTest(testDispatcher) {
        val isOff = mutableListOf<Boolean>()
        onFetch = { isOff += default.isRunning }
        val note = RelativePath("Web sources/Axiom.md")
        store.texts[note] = CLIPPED
        scanner.addNote(NoteFile(note, null, null))

        val viewModel = asked()
        viewModel.onIntent(ClipIntent.OnClipDeep(2))
        advanceUntilIdle()
        val clipped = isOff.size
        viewModel.onIntent(ClipIntent.OnUpdate(note))
        advanceUntilIdle()

        assertEquals(listOf(true, true, true), listOf(clipped > 0, isOff.size > clipped, isOff.all { it }))
    }

    @Test
    fun `the address edited while its page is fetched does not change what is clipped`() = runTest(testDispatcher) {
        val fetched = CompletableDeferred<Unit>()
        onFetch = { fetched.await() }
        val viewModel = asked()

        viewModel.onIntent(ClipIntent.OnUrlChange("https://x.com/other"))
        fetched.complete(Unit)
        advanceUntilIdle()
        viewModel.onIntent(ClipIntent.OnClipPage)
        advanceUntilIdle()

        assertEquals(listOf(RelativePath("web sources/Introduction.md")), store.texts.keys.toList())
    }

    @Test
    fun `clipping leaves what is known of the last update and its dialog as they were`() = runTest(testDispatcher) {
        val viewModel = viewModel()
        viewModel.onIntent(ClipIntent.OnUpdate(WebSourcesFolder.PATH, true))
        advanceUntilIdle()
        val updated = viewModel.state.value.update

        asked(viewModel = viewModel).onIntent(ClipIntent.OnClipPage)
        advanceUntilIdle()
        val clipped = viewModel.state.value.update
        viewModel.onIntent(ClipIntent.OnOpen)
        viewModel.onIntent(ClipIntent.OnDismiss)

        assertEquals(
            listOf(ClipUpdateState(UpdateStep.Done(), true, 0), updated, updated),
            listOf(updated, clipped, viewModel.state.value.update)
        )
    }

    private companion object {
        const val VAULT = "/vault"

        const val CLIPPED = "---\nsource: \"https://x.com/docs/integrations/axiom\"\n" +
            "clipped: 2026-10-01\n---\n\n# Title\n\n## Original text\n\nOld text.\n"
        const val URL = "https://x.com/docs/integrations/introduction"
        const val PREFIX = "https://x.com/docs/integrations/"
    }
}
