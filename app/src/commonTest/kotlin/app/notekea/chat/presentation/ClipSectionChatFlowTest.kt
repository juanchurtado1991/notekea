package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.chat.domain.writing.PageProblem
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.domain.writing.SectionAsked
import app.notekea.chat.domain.writing.WebPageClipper
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A pasted documentation page in the chat: it asks, and the button clips the page with its links on one card. */
@OptIn(ExperimentalCoroutinesApi::class)
class ClipSectionChatFlowTest : ViewModelTestBase() {
    private var calls = 0

    // The loop clips the page the request writes: asked of the whole vault, a request goes to it.
    private val engine = FakeLlmEngine().apply {
        reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"web","skill":"none"}"""

                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages, AskedChange.NEW_NOTE)

                // Each turn clips the page, then proposes the clip.
                asked.startsWith(prefix = "You work on a task in the person's notes") ->
                    if (calls++ % 2 == 0) CLIP else PROPOSE

                else -> ""
            }
        }
    }

    private val depths = mutableListOf<Int>()
    private val counts = mutableListOf<Int>()
    private var progressShown: () -> Unit = {}

    private val clipper = object : WebPageClipper {
        override suspend fun clip(url: String) = Outcome.Success(value = draft(name = "Overview"))

        override suspend fun sectionOf(url: String, language: String?) = Outcome.Success(
            value = SectionAsked(url = url, prefix = "https://x.com/docs/", count = 2, more = 0)
        )

        // A deep choice is counted first: the links are followed, the person told how many, nothing clipped yet.
        override suspend fun counted(
            url: String,
            depth: Int,
            onProgress: suspend (PageProgress) -> Unit
        ): Outcome<SectionAsked, PageProblem> {
            counts += depth
            onProgress(PageProgress(found = FOUND))

            return Outcome.Success(
                value = SectionAsked(
                    url = url,
                    prefix = "https://x.com/docs/",
                    count = FOUND,
                    more = 0,
                    depth = depth,
                    isCounted = true
                )
            )
        }

        override suspend fun clipSection(
            url: String,
            isEvery: Boolean,
            depth: Int,
            onProgress: suspend (PageProgress) -> Unit
        ): Outcome<List<NoteDraft>, PageProblem> {
            depths += depth
            onProgress(PageProgress(found = FOUND))
            progressShown()

            onProgress(
                PageProgress(done = 1, total = FOUND, url = "https://x.com/docs/axiom")
            )

            return clips()
        }

        private fun clips() = Outcome.Success(
            value = listOf(draft(name = "Overview"), draft(name = "Overview/Axiom"), draft(name = "Overview/Datadog"))
        )
    }

    @Test
    fun `a pasted page is asked about, and This page and 2 more proposes them all`() =
        runTest(testDispatcher) {
            val viewModel = chatViewModel(
                engine = engine,
                store = FakeNoteContentStore(),
                index = FakeVectorIndex(),
                embedder = FakeTextEmbedder(),
                runner = FakeActionRunner(),
                history = FakeChatHistoryStore(),
                clipboard = FakeTextClipboard(),
                clipper = clipper
            )

            viewModel.onIntent(intent = ChatIntent.OnNotesChange(notes = listOf(entry(path = "Home.md"))))
            viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
            advanceUntilIdle()
            viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = "clip $URL"))
            viewModel.onIntent(intent = ChatIntent.OnSend)
            advanceUntilIdle()

            val asked = viewModel.state.value.entries.last()

            viewModel.onIntent(
                intent = ChatIntent.OnSectionChoose(id = asked.id, isWhole = true)
            )

            advanceUntilIdle()

            val chosen = viewModel.state.value.entries.last()

            assertEquals(
                // No action card on the asking turn: it was drawn in place of the question, which never showed.
                expected = listOf<Any?>(2, null, "clip $URL", true, 3),
                actual = listOf(
                    asked.sectionAsked?.count,
                    asked.action,
                    chosen.question,
                    isAsked(request = "clip $URL with its linked pages"),
                    chosen.action?.steps?.single()?.content?.size
                )
            )
        }

    private fun draft(name: String) = NoteDraft(
        path = RelativePath(value = "Web sources/$name.md"),
        text = name
    )

    // The developer's request of 2026-11-13: a documentation takes minutes, and the chat said nothing meanwhile.
    // A deep choice is counted first, and clipped once its count is confirmed.
    @Test
    fun `two levels deep is counted and asked again, then clipped, the chat showing how many pages`() =
        runTest(testDispatcher) {
            val viewModel = asked()
            var shown: PageProgress? = null
            progressShown = { shown = last(viewModel).progress }

            choose(viewModel)
            val counted = last(viewModel)
            val nothingClipped = depths.toList()
            choose(viewModel)
            val chosen = last(viewModel)

            assertEquals(
                expected = listOf<Any?>(
                    "clip $URL",
                    FOUND to true,
                    emptyList<Int>(),
                    listOf(2),
                    "clip $URL",
                    listOf(2),
                    PageProgress(found = FOUND),
                    3
                ),
                actual = listOf(
                    counted.question,
                    counted.sectionAsked?.let {
                        it.count to it.isCounted
                    },
                    nothingClipped,
                    counts,
                    chosen.question,
                    depths,
                    shown,
                    chosen.action?.steps?.single()?.content?.size
                )
            )
        }

    // The code review of 2026-12-01: the request a button words in English became the person's message, and set the
    // turn's language, in a Spanish chat.
    @Test
    fun `a choice in a Spanish chat keeps the person's words and language, and the loop acts on its request`() =
        runTest(testDispatcher) {
            val question = "recorta esta página para mis notas: $URL"
            val viewModel = asked(question = question)

            viewModel.onIntent(
                intent = ChatIntent.OnSectionChoose(
                    id = last(viewModel).id,
                    isWhole = false
                )
            )

            advanceUntilIdle()
            val chosen = last(viewModel)

            assertEquals(
                expected = listOf<Any?>(question, ReplyLanguage.SPANISH, true),
                actual = listOf(
                    chosen.question,
                    chosen.language,
                    isAsked(request = "clip only $URL")
                )
            )
        }

    // Whether the loop was given [request] to work on.
    private fun isAsked(request: String): Boolean = engine.generated.any { messages ->
        messages.any {
            request in it.text
        }
    }

    private fun last(viewModel: ChatViewModel) = viewModel.state.value.entries.last()

    // "Go deeper" on the question the chat shows last.
    private fun TestScope.choose(viewModel: ChatViewModel) {
        viewModel.onIntent(
            intent = ChatIntent.OnSectionChoose(
                id = last(viewModel).id,
                isWhole = true,
                depth = 2
            )
        )

        advanceUntilIdle()
    }

    // A chat that was asked to clip the page, and asks back about its links.
    private fun TestScope.asked(question: String = "clip $URL"): ChatViewModel {
        val viewModel = chatViewModel(
            engine = engine,
            store = FakeNoteContentStore(),
            index = FakeVectorIndex(),
            embedder = FakeTextEmbedder(),
            runner = FakeActionRunner(),
            history = FakeChatHistoryStore(),
            clipboard = FakeTextClipboard(),
            clipper = clipper
        )

        viewModel.onIntent(intent = ChatIntent.OnNotesChange(notes = listOf(entry(path = "Home.md"))))
        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
        advanceUntilIdle()
        viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = question))
        viewModel.onIntent(intent = ChatIntent.OnSend)
        advanceUntilIdle()

        return viewModel
    }

    private companion object {
        const val URL = "https://x.com/docs/overview"
        const val FOUND = 12
        const val CLIP = """{"tool":"clip","url":"$URL"}"""
        const val PROPOSE = """{"tool":"propose","summary":"Clipped."}"""
    }
}
