package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.context.StepMemory
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.QuestionBeside
import app.notekea.chat.domain.loop.StepRecall
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.model.WordsReader
import app.notekea.chat.domain.skill.Skill
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.app.ShowTools
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.TurnRoute
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.core.web.domain.Countries
import app.notekea.core.web.domain.SourceTrust

/**
 * How a turn of the loop starts from the person's memory and the task's frame (`docs/agent-memory.md`,
 * `docs/agent-frame.md`, `docs/agent-web.md`): what its tools work with (the country a search is made in, the sites
 * trusted, the notes the task means) and the memory's lines the model is given.
 */
internal object TurnSetup {
    private const val MOST_LAST = 3

    /**
     * The person's notes of [notes]: Notekea's own folder (the memory, the instructions, the skills) is read through
     * the vault guide alone, never worked on (dogfood 2026-12-07: a page's address appended to the memory).
     */
    fun ownOf(notes: Collection<NoteEntry>): List<NoteEntry> =
        notes.filterNot { MemoryNote.isOwn(path = it.file.path) }

    /** The [own] notes a task asked of a note or a folder means: those in its [scope], or all of them. */
    fun lookedOf(
        own: List<NoteEntry>,
        scope: Set<RelativePath>?
    ): List<NoteEntry> = scope?.let { only ->
        own.filter {
            it.file.path in only
        }
    } ?: own

    /**
     * [context] as the turn's [tools] may use it: the app's themes are named only to the work that sets one. Beside a
     * note's, in an empty vault the only names the E4B read, they became a folder ("Themes"), a tag searched ("sky")
     * and a new folder's options.
     */
    fun namedOf(context: ActionContext, tools: ToolRegistry): ActionContext {
        val setsTheme = tools[ShowTools.SET_THEME] != null
        return if (setsTheme) context else context.copy(themes = emptyList())
    }

    /** The tools a turn sent down [route] is given: its work's, without those the route withholds. */
    suspend fun toolsOf(
        toolsets: Toolsets,
        route: TurnRoute,
        turn: ToolContext,
        memory: StepMemory?
    ): ToolRegistry {
        val given = toolsets.of(
            kind = route.kind,
            task = turn.task,
            isWeb = route.isWeb,
            writes = route.asked?.writes,
            isChange = route.asked?.changes?.isNotEmpty() == true,
            isAsked = QuestionBeside.isIn(context = turn)
        )

        val tools = route.withheld.fold(initial = given) { left, name -> left.without(name = name) }

        return StepRecall.toolsOf(tools = tools, memory = memory)
    }

    fun contextOf(
        task: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        today: String,
        remembered: List<MemoryLine>,
        openNote: RelativePath?,
        frame: TaskFrame? = null,
        sources: List<String> = emptyList(),
        scope: Set<RelativePath>? = null,
        asksFirst: Boolean = false,
        charts: Set<RelativePath> = emptySet(),
        skill: Skill? = null,
        lastNotes: List<String> = emptyList(),
        lastProperties: List<String> = emptyList(),
        routed: WorkKind? = null,
        lastAnswer: String? = null,
        reading: Asked? = null,
        waiting: List<ActionStep> = emptyList(),
        words: WordsReader? = null,
        templates: String? = null
    ): ToolContext = ToolContext(
        vaultPath = vaultPath,
        notes = notes,
        scope = scope,
        task = task,
        openNote = openNote,
        today = CalendarDate.ofIso(text = today),
        country = countryOf(task = task, remembered = remembered),
        trust = SourceTrust(sources = sources, memory = remembered),
        frame = frame,
        asksFirst = asksFirst,
        charts = charts,
        skill = skill,
        lastNotes = lastNotes,
        lastProperties = lastProperties,
        newNotes = newNotesOf(remembered = remembered),
        remembered = remembered.map { it.text },
        routed = routed,
        lastAnswer = lastAnswer,
        waiting = waiting.map { it.kind }.toSet(),
        reading = reading,
        words = words,
        templates = templates ?: TemplateSettings.DEFAULT_FOLDER
    )

    /**
     * Which notes, and which entries in them, the task means. Writing is framed too, as a change: "add a misc line
     * to the budget" means one of two budgets.
     * A note written from nothing is counted "none" and frames nothing. The notes [nearOf] it come first.
     */
    suspend fun frameOf(
        task: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        memory: List<MemoryLine>,
        kind: WorkKind,
        context: ActionContext,
        frames: FrameSource?,
        openNote: RelativePath?
    ): TaskFrame? = frames?.of(
        task = task,
        vaultPath = vaultPath,
        notes = notes,
        memory = memory,
        near = nearOf(context = context, notes = notes, openNote = openNote),
        isChange = kind == WorkKind.ORGANIZE || kind == WorkKind.WRITE,
        today = context.today
    )

    /**
     * The notes a task may mean without naming them ("format that note"): the open one, then those the chat's last
     * answer wrote, changed or cited ([ActionContext.lastNotes], by path or a new note's title).
     */
    fun nearOf(
        context: ActionContext,
        notes: Collection<NoteEntry>,
        openNote: RelativePath?
    ): List<RelativePath> {
        val last = context.lastNotes.mapNotNull { named ->
            notes
                .firstOrNull {
                    it.file.path.bare() == named
                }
                ?.file
                ?.path
                ?: notes.firstOrNull { it.file.path.nameWithoutExtension == named }?.file?.path
        }

        // A few: an answer that cited many notes would push out of the frame a note the next task names.
        return (listOfNotNull(openNote) + last.take(n = MOST_LAST)).distinct()
    }

    /** The memory's lines that bear on [task]: those the frame's model and the loop's model are given. */
    fun relevantOf(
        task: String,
        remembered: List<MemoryLine>,
        isWeb: Boolean
    ): List<MemoryLine> = MemoryLines.relevantTo(lines = remembered, task = task, isWeb = isWeb)

    /**
     * The lines the loop's model is given: the [relevant] ones, but not a line naming a note the frame shows and says
     * the task does not mean. The request wins over the memory: "the household budget" is not the budget the memory
     * means when the frame says the task's words mean the other one.
     */
    fun memoryOf(relevant: List<MemoryLine>, frame: TaskFrame?): List<MemoryLine> {
        val others = frame?.others?.map { it.bare().lowercase() }.orEmpty()

        if (others.isEmpty()) return relevant

        return relevant.filterNot { line ->
            line.names.any { named ->
                val link = named
                    .note
                    .removeSuffix(suffix = RelativePath.MARKDOWN_EXTENSION)
                    .lowercase()

                others.any {
                    if ('/' in link) it == link else it.substringAfterLast(delimiter = '/') == link
                }
            }
        }
    }

    // The country a search is made in: the one the task names, else the one the memory says the person lives in.
    // The line Settings writes for it ("I live in …") says so before one that names a country in passing ("a
    // teacher from Bristol, England").
    // The folder Settings → Chat memory says new notes go in, as its line writes it.
    private fun newNotesOf(remembered: List<MemoryLine>): String? {
        val prefix = MemoryField.NEW_NOTES.prefix
        val line = remembered.firstOrNull { it.text.startsWith(prefix = prefix) } ?: return null

        return line
            .text
            .removePrefix(prefix = prefix)
            .trim()
            .ifEmpty { null }
    }

    private fun countryOf(
        task: String,
        remembered: List<MemoryLine>
    ): String? = Countries.codeIn(text = task) ?: remembered
        .filter { it.section == MemorySection.ABOUT }
        .sortedByDescending { it.text.startsWith(prefix = MemoryField.COUNTRY.prefix) }
        .firstNotNullOfOrNull { Countries.codeIn(text = it.text) }

    /** The vault's charts, and the ones the last answer drew. */
    fun chartsOf(context: ActionContext): Set<RelativePath> = (context.lastNotes + context.charts)
        .map { RelativePath(value = it) }
        .filter { it.isChart }
        .toSet()
}
