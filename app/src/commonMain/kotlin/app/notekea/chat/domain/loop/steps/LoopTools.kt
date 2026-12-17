package app.notekea.chat.domain.loop.steps

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.ActionRunner
import app.notekea.chat.domain.plan.PageReader
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.app.CalculateTool
import app.notekea.chat.domain.tool.app.CountTool
import app.notekea.chat.domain.tool.app.DateTool
import app.notekea.chat.domain.tool.app.DaysTool
import app.notekea.chat.domain.tool.app.ShowTools
import app.notekea.chat.domain.tool.app.TallyTool
import app.notekea.chat.domain.tool.change.AppendTool
import app.notekea.chat.domain.tool.change.ChangeLineTool
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.MemoryTool
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.lookup.FetchTool
import app.notekea.chat.domain.tool.lookup.FindTool
import app.notekea.chat.domain.tool.lookup.PagePassages
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.lookup.SearchTool
import app.notekea.chat.domain.tool.lookup.TasksTool
import app.notekea.chat.domain.tool.reading.DigestTool
import app.notekea.chat.domain.tool.reading.LinksTool
import app.notekea.chat.domain.tool.reading.ListTool
import app.notekea.chat.domain.tool.reading.OutlineTool
import app.notekea.chat.domain.tool.web.WebSearchTool
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.chat.domain.tool.work.AskUserTool
import app.notekea.chat.domain.tool.work.HandTool
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.web.domain.WebSearchProvider

/**
 * The loop's toolsets as the app builds them (`docs/agent-loop.md`, "Toolsets"): what each kind of work is given,
 * every set ending in a way to ask the person and a way to end.
 */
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
        val search = SearchTool(passageSearch = passageSearch, noteTextCache = noteTextCache)

        val read = ReadTool(noteTextCache = noteTextCache)
        val outline = OutlineTool(noteTextCache = noteTextCache)
        val list = ListTool(actionRunner = actionRunner)
        val find = FindTool(actionRunner = actionRunner)
        val tasks = TasksTool(actionRunner = actionRunner)
        val ask = AskUserTool()
        val answer = AnswerTool()
        val propose = ProposeTool()

        val digest = DigestTool(llmEngine = llmEngine, noteTextCache = noteTextCache)

        val links = LinksTool(
            noteTextCache = noteTextCache,
            linkFinder = linkFinder,
            actionRunner = actionRunner
        )

        val looking = listOf(search, read, find, tasks, list)

        // "Tag every note that links to Budget 2026", "the recipes the menu uses": a change to the notes a note's
        // links name, so organizing and writing have the links too.
        val linking = looking + links
        val shows = ShowTools.of(setTheme = { actionRunner.setTheme(theme = it) })
        val changes = ChangeTools
        val append = AppendTool(noteTextCache = noteTextCache)

        return Toolsets(
            byKind = mapOf(
                WorkKind.ASK to linking + listOf(outline, digest) + figures() + listOf(ask, answer),
                WorkKind.WRITE to linking + listOf(
                    outline,
                    changes.writeNote,
                    changes.createNote,
                    changes.notesFromText,
                    append,
                    changes.rewriteNote,
                    // A note written often comes with a task for it; the router may also send "add a task" here.
                    changes.addTask,
                    DateTool(),
                    // A total or a figure written into a note is worked out by the app, never made up.
                    CalculateTool(),
                    changes.makeCards,
                    changes.makeChart,
                    MemoryTool.remember,
                    ask,
                    propose
                ),
                WorkKind.ORGANIZE to linking + organizing(
                    ask = ask,
                    ends = listOf(propose, answer)
                ),
                // Shown at once, after looking up the note or the heading the request means.
                WorkKind.APP to looking + shows + listOf(HandTool.help, ask, answer),
                WorkKind.WEB to listOf(
                    WebSearchTool(provider = webSearch),
                    FetchTool(pageReader = pageReader, pagePassages = pagePassages),
                    search,
                    read,
                    changes.clip,
                    // Research asked as a note: the pages written into a new one, citing each (2026-12-07: without
                    // it, the E4B appended a pomodoro research to a note of its own choosing, twelve times).
                    changes.writeNote,
                    // "Look up … and add it to my trip note": what the pages say, appended with their links.
                    append,
                    ask,
                    propose,
                    answer
                )
            )
        )
    }

    // Figures worked out by the app: from the lines the model names, checked against the notes (`tally`), an
    // expression, days between dates, and a figure a note writes many times (`docs/agent-figures.md`).
    private fun figures(): List<ChatTool> = listOf(
        TallyTool(noteTextCache = noteTextCache),
        CalculateTool(),
        DaysTool(),
        CountTool(noteTextCache = noteTextCache)
    )

    // Organizing, with a note to write as it is often asked with the tasks or tags it is about, a note's own text put
    // in order, and an answer: without them, "ordena mejor mi receta" or a question routed here wrote a new note.
    private fun organizing(ask: AskUserTool, ends: List<ChatTool>): List<ChatTool> = listOf(
        DateTool(),
        ChangeTools.writeNote,
        ChangeTools.createNote,
        AppendTool(noteTextCache = noteTextCache),
        ChangeTools.rewriteNote,
        ChangeTools.addTag,
        ChangeTools.setProperty,
        ChangeTools.addTask,
        ChangeTools.completeTask,
        ChangeLineTool(noteTextCache = noteTextCache),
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
