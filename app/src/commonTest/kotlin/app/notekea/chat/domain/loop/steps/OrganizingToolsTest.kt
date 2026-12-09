package app.notekea.chat.domain.loop.steps

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.PageProblem
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.web.pagePassagesOf
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.web.domain.WebSearchProblem
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The user suite of 2026-12-09: "ordena mejor mi receta de pancakes" and "dame una idea de cena", routed as
 * organizing, could only write a new note. Organizing also writes a note again and answers.
 */
class OrganizingToolsTest {
    @Test
    fun `organizing writes a note again and answers`() {
        val engine = FakeLlmEngine()
        val cache = NoteTextCache(contentStore = FakeNoteContentStore())

        val toolsets = LoopTools(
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

        val names = toolsets
            .of(kind = WorkKind.ORGANIZE, task = "ordena mejor mi receta", isWeb = false)
            .tools
            .map { it.name }

        assertEquals(
            expected = listOf(true, true),
            actual = listOf(ChangeTools.rewriteNote.name in names, AnswerTool.NAME in names)
        )
    }
}
