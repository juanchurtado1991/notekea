package app.notekea.chat.domain.loop.steps

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.plan.PageProblem
import app.notekea.chat.domain.tool.web.pagePassagesOf
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.web.domain.WebSearchProblem

/** The loop's toolsets as the app builds them, every service a fake that finds nothing. */
fun loopToolsets(): Toolsets {
    val engine = FakeLlmEngine()
    val cache = NoteTextCache(contentStore = FakeNoteContentStore())

    return LoopTools(
        llmEngine = engine,
        passageSearch = PassageSearch(
            textEmbedder = FakeTextEmbedder(),
            vectorIndex = FakeVectorIndex(),
            noteTextCache = cache,
            llmEngine = engine
        ),
        noteTextCache = cache,
        actionRunner = FakeActionRunner(),
        pageReader = { Outcome.Failure(error = PageProblem.OFFLINE) },
        pagePassages = pagePassagesOf(),
        linkFinder = JetBrainsMarkdownLinkFinder(),
        webSearch = { _, _ -> Outcome.Failure(error = WebSearchProblem.OFFLINE) }
    ).toolsets()
}
