package app.notekea.feature.chat.domain.loop

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.web.domain.WebSearchProvider
import app.notekea.feature.chat.domain.actions.ActionRunner
import app.notekea.feature.chat.domain.answer.PassageSearch
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.app.CalculateTool
import app.notekea.feature.chat.domain.tools.app.CountTool
import app.notekea.feature.chat.domain.tools.app.DateTool
import app.notekea.feature.chat.domain.tools.app.DaysTool
import app.notekea.feature.chat.domain.tools.app.ShowTools
import app.notekea.feature.chat.domain.tools.app.TallyTool
import app.notekea.feature.chat.domain.tools.change.ChangeLineTool
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.CompleteTaskTool
import app.notekea.feature.chat.domain.tools.change.MemoryTool
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.lookup.FindTool
import app.notekea.feature.chat.domain.tools.lookup.PagePassages
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.lookup.SearchTool
import app.notekea.feature.chat.domain.tools.lookup.TasksTool
import app.notekea.feature.chat.domain.tools.reading.DigestTool
import app.notekea.feature.chat.domain.tools.reading.LinksTool
import app.notekea.feature.chat.domain.tools.reading.ListTool
import app.notekea.feature.chat.domain.tools.reading.OutlineTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.tools.work.AskUserTool
import app.notekea.feature.chat.domain.tools.work.HandTool
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.domain.writing.PageReader

class LoopTools(
    private val llmEngine: LlmEngine,
    private val passageSearch: PassageSearch,
    private val noteTextCache: NoteTextCache,
    private val actionRunner: ActionRunner,
    private val pageReader: PageReader,
    private val pagePassages: PagePassages,
    private val linkFinder: LinkFinder,
    private val webSearch: WebSearchProvider
) {
    fun toolsets(): Toolsets {
        val search = SearchTool(passageSearch, noteTextCache)

        val read = ReadTool(noteTextCache)
        val outline = OutlineTool(noteTextCache)
        val list = ListTool(actionRunner)
        val find = FindTool(actionRunner)
        val tasks = TasksTool(actionRunner)
        val ask = AskUserTool()
        val answer = AnswerTool()
        val propose = ProposeTool()

        val digest = DigestTool(llmEngine, noteTextCache)

        val links = LinksTool(
            noteTextCache,
            linkFinder,
            actionRunner
        )

        val looking = listOf(search, read, find, tasks, list)

        val linking = looking + links
        val shows = ShowTools.of({ actionRunner.setTheme(it) })
        val changes = ChangeTools

        return Toolsets(
            mapOf(
                WorkKind.ASK to linking + listOf(outline, digest) + figures() + listOf(ask, answer),
                WorkKind.WRITE to linking + listOf(
                    outline,
                    changes.writeNote,
                    changes.createNote,
                    changes.notesFromText,
                    changes.append,
                    changes.rewriteNote,
                    changes.addTask,
                    DateTool(),
                    CalculateTool(),
                    changes.makeCards,
                    changes.makeChart,
                    MemoryTool.remember,
                    ask,
                    propose,
                    answer
                ),
                WorkKind.ORGANIZE to linking + organizing(ask, listOf(propose, answer)),
                WorkKind.APP to looking + shows + listOf(HandTool.help, ask, answer),
                WorkKind.WEB to listOf(
                    WebSearchTool(webSearch),
                    FetchTool(pageReader, pagePassages),
                    search,
                    read,
                    changes.clip,
                    changes.writeNote,
                    changes.append,
                    ask,
                    propose,
                    answer
                )
            )
        )
    }

    private fun figures(): List<ChatTool> = listOf(
        TallyTool(noteTextCache),
        CalculateTool(),
        DaysTool(),
        CountTool(noteTextCache)
    )

    private fun organizing(ask: AskUserTool, ends: List<ChatTool>): List<ChatTool> = listOf(
        DateTool(),
        ChangeTools.writeNote,
        ChangeTools.createNote,
        ChangeTools.append,
        ChangeTools.rewriteNote,
        ChangeTools.addTag,
        ChangeTools.setProperty,
        ChangeTools.addTask,
        CompleteTaskTool(noteTextCache),
        ChangeLineTool(noteTextCache),
        ChangeTools.link,
        ChangeTools.move,
        ChangeTools.rename,
        ChangeTools.createFolder,
        ChangeTools.trash,
        ChangeTools.bookmark,
        MemoryTool.remember,
        MemoryTool.forget,
        ask
    ) + ends
}
