package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.context.StepMemory
import app.notekea.chat.domain.frame.AskedDays
import app.notekea.chat.domain.frame.FrameReason
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.QuestionBeside
import app.notekea.chat.domain.loop.StepRecall
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.app.ShowTools
import app.notekea.chat.domain.understand.TurnRoute
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * How a turn starts from the person's memory and the task's frame: what its tools work with (the search country,
 * trusted sites, the notes the task means) and the memory lines the model is given.
 */
internal object TurnSetup {
    private const val MOST_LAST = 3

    /** [notes] without Notekea's own folder (memory, instructions, skills), which only the vault guide reads. */
    fun ownOf(notes: Collection<NoteEntry>): List<NoteEntry> = notes.filterNot { MemoryNote.isOwn(it.file.path) }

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
     * [context] as the turn's [tools] may use it: the app's theme names are given only to the work that sets a theme,
     * as a small model took them for folders and tags.
     */
    fun namedOf(context: ActionContext, tools: ToolRegistry): ActionContext {
        val setsTheme = tools[ShowTools.SET_THEME] != null
        return if (setsTheme) context else context.copy(themes = emptyList())
    }

    /**
     * [context] in the language [route]'s request was read to ask the reply in; the chat's before it when that does not
     * tell ("ok") or a button worded it.
     */
    fun spokenIn(context: ActionContext, route: TurnRoute): ActionContext {
        val isKept = context.isLanguageKept && context.language != null
        val read = route.asked?.language?.takeIf { it.isNotEmpty() }
        return if (isKept || read == null) context else context.copy(language = read)
    }

    /** The tools a turn sent down [route] is given: its work's, without those the route withholds. */
    suspend fun toolsOf(
        toolsets: Toolsets,
        route: TurnRoute,
        turn: ToolContext,
        memory: StepMemory?
    ): ToolRegistry {
        val given = toolsets.of(
            route.kind,
            turn.task,
            route.isWeb,
            route.asked?.writes,
            route.asked?.changes?.isNotEmpty() == true,
            QuestionBeside.isIn(turn)
        )

        return StepRecall.toolsOf(
            given.without(route.withheld),
            memory
        )
    }

    /**
     * Which notes, and which entries in them, the task means; writing is framed too ("add a misc line to the budget"
     * means one of two). A note written from nothing frames nothing; the notes [nearOf] it come first.
     */
    suspend fun frameOf(
        task: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        memory: List<MemoryLine>,
        kind: WorkKind,
        context: ActionContext,
        frames: FrameSource,
        isScoped: Boolean,
        openNote: RelativePath?,
        days: List<String> = emptyList(),
        daysSaid: String = ""
    ): TaskFrame? = frames.of(
        task,
        vaultPath,
        notes,
        memory,
        near = nearOf(context, notes, openNote),
        isChange = kind == WorkKind.ORGANIZE || kind == WorkKind.WRITE,
        days = AskedDays(context.today, days, daysSaid),
        isScoped = isScoped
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
                }?.file
                ?.path
                ?: notes.firstOrNull { it.file.path.nameWithoutExtension == named }?.file?.path
        }

        // A few: an answer that cited many notes would push out of the frame a note the next task names.
        return (listOfNotNull(openNote) + last.take(MOST_LAST)).distinct()
    }

    /**
     * The lines the loop's model is given: the [remembered] ones that fit, without a line naming a note the frame says
     * the task does not mean; the request wins over the memory.
     */
    fun memoryOf(remembered: List<MemoryLine>, frame: TaskFrame?): List<MemoryLine> {
        val others = frame?.others.orEmpty()

        val meant = remembered.filterNot { line ->
            line.names.any { named ->
                others.any { MemoryLines.isLinkTo(named.note, it.value) }
            }
        }

        return MemoryLines.given(meant)
    }

    /**
     * The lines of [remembered] the [frame] of [task] went by, those a turn says it used: with a name that means the
     * frame's one note, and that is what settled it or is written in the task. A line only given is none.
     */
    fun usedOf(
        task: String,
        remembered: List<MemoryLine>,
        frame: TaskFrame?
    ): List<MemoryLine> {
        val meant = frame?.meant ?: return emptyList()

        val naming = remembered.filter { line ->
            line.names.any { MemoryLines.isLinkTo(it.note, meant.value) }
        }

        val written = naming.filter { line -> line.names.any { MemoryLines.says(task, it.said) } }

        return when (frame.reason) {
            FrameReason.MEMORY -> written.ifEmpty { naming }
            FrameReason.PICK -> written
            FrameReason.NAMES, FrameReason.TALKED, FrameReason.NONE -> emptyList()
        }
    }

    /** The folder Settings → Chat memory says new notes go in, as its line writes it. */
    fun newNotesOf(remembered: List<MemoryLine>): String? {
        val prefix = MemoryField.NEW_NOTES.prefix
        val line = remembered.firstOrNull { it.text.startsWith(prefix) } ?: return null

        return line
            .text
            .removePrefix(prefix = prefix)
            .trim()
            .ifEmpty { null }
    }

    /**
     * What [remembered] says of where the person lives: the line Settings writes for it alone, else every line about
     * them; empty with none.
     */
    fun homeOf(remembered: List<MemoryLine>): String {
        val about = remembered.filter { it.section == MemorySection.ABOUT }.map { it.text }
        return about.firstOrNull { it.startsWith(MemoryField.COUNTRY.prefix) } ?: about.joinToString("\n")
    }

    /** The vault's charts, and the ones the last answer drew. */
    fun chartsOf(context: ActionContext): Set<RelativePath> = (context.lastNotes + context.charts)
        .map { RelativePath(it) }
        .filter { it.isChart }
        .toSet()
}
