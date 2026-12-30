package app.notekea.feature.chat.domain.loop

import app.notekea.core.common.Outcome
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.index.FakeVectorIndex
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.chat.domain.actions.FakeActionRunner
import app.notekea.feature.chat.domain.answer.PassageSearch
import app.notekea.feature.chat.domain.tools.web.pagePassagesOf

fun loopToolsets(): Toolsets {
    val engine = FakeLlmEngine()
    val cache = NoteTextCache(FakeNoteContentStore())

    return LoopTools(
        engine,
        PassageSearch(
            FakeTextEmbedder(),
            FakeVectorIndex(),
            cache,
            engine
        ),
        cache,
        FakeActionRunner(),
        { Outcome.Failure(PageProblem.OFFLINE) },
        pagePassagesOf(),
        JetBrainsMarkdownLinkFinder(),
        { _, _ -> Outcome.Failure(WebSearchProblem.OFFLINE) }
    ).toolsets()
}
