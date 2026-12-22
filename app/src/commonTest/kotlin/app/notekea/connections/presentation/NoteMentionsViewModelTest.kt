package app.notekea.connections.presentation

import app.notekea.connections.domain.FindMentionsUseCase
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.mentions.LinkMentionUseCase
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Linked and Unlinked: they follow the open note and the vault's notes, and Link turns an unlinked
 * mention into a link, which moves it to Linked.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NoteMentionsViewModelTest : ViewModelTestBase() {
    private val contents = FakeNoteContentStore()

    private fun viewModel() = NoteMentionsViewModel(
        VAULT,
        FindMentionsUseCase(
            JetBrainsMarkdownLinkFinder(),
            JetBrainsMarkdownMentionFinder()
        ),
        LinkMentionUseCase(
            contents,
            ApplyLinkUpdatesUseCase(contents)
        ),
        NoteTextCache(contents),
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `opening a note lists the notes that link to it and those that only name it`() = runTest(
        testDispatcher
    ) {
        val viewModel = started()

        assertEquals(
            listOf(WELCOME) to listOf(LISBON),
            viewModel.state.value.mentions.let { found ->
                found.linked.map { it.source } to found.unlinked.map { it.source }
            }
        )
    }

    @Test
    fun `Link turns the mention into a link, and the vault changing moves the note to Linked`() = runTest(
        testDispatcher
    ) {
        val viewModel = started()

        viewModel.onIntent(
            NoteMentionsIntent.OnLink(
                viewModel.state.value.mentions.unlinked
                    .single()
            )
        )

        advanceUntilIdle()

        viewModel.onIntent(
            NoteMentionsIntent.OnNotesChange(notes(LISBON))
        )

        advanceUntilIdle()

        assertEquals(
            Triple(
                "We ate [[Arepas|arepas]] by the river.",
                listOf(LISBON, WELCOME),
                null
            ),
            Triple(
                contents.texts.getValue(LISBON),
                viewModel.state.value.mentions.linked
                    .map { it.source },
                viewModel.state.value.linkFailed
            )
        )
    }

    @Test
    fun `a mention whose note changed meanwhile is not linked, and says so`() = runTest(
        testDispatcher
    ) {
        val viewModel = started()

        val mention = viewModel.state.value.mentions.unlinked
            .single()

        contents.texts[LISBON] = "Another day, other plans."

        viewModel.onIntent(NoteMentionsIntent.OnLink(mention))
        advanceUntilIdle()

        assertEquals(
            LISBON to "Another day, other plans.",
            viewModel.state.value.linkFailed to contents.texts.getValue(LISBON)
        )
    }

    @Test
    fun `a search that fails says so and keeps what it found, and Try again finds it`() = runTest(
        testDispatcher
    ) {
        val viewModel = started()
        val found = viewModel.state.value.mentions

        contents.onRead = { error("The disk went away") }

        viewModel.onIntent(
            NoteMentionsIntent.OnNotesChange(notes(LISBON))
        )

        advanceUntilIdle()
        val failed = viewModel.state.value
        contents.onRead = {}
        viewModel.onIntent(NoteMentionsIntent.OnRetry)
        advanceUntilIdle()

        assertEquals(
            Triple(true, found, false),
            Triple(
                failed.searchFailed,
                failed.mentions,
                viewModel.state.value.searchFailed
            )
        )
    }

    private fun kotlinx.coroutines.test.TestScope.started(): NoteMentionsViewModel {
        contents.texts[AREPAS] = "# Arepas"
        contents.texts[WELCOME] = "Cook [[Arepas]] on Sundays."
        contents.texts[LISBON] = "We ate arepas by the river."
        val viewModel = viewModel()
        viewModel.onIntent(NoteMentionsIntent.OnNotesChange(notes()))
        viewModel.onIntent(NoteMentionsIntent.OnNoteChange(AREPAS))
        advanceUntilIdle()
        return viewModel
    }

    /** The vault's notes; [changed] has a later date, as the tree has it after the file changed. */
    private fun notes(changed: RelativePath? = null): Map<RelativePath, NoteEntry> = listOf(
        AREPAS,
        WELCOME,
        LISBON
    ).associateWith { path ->
        entry(
            path.value,
            if (path == changed) CHANGE_MILLIS else 0L
        )
    }

    private companion object {
        const val VAULT = "/home/ana/Notes"
        const val CHANGE_MILLIS = 1_000L
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val WELCOME = RelativePath("Welcome.md")
        val LISBON = RelativePath("Travel/Lisbon trip.md")
    }
}
