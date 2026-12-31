package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.templates.Templates
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.context.StepMemory
import app.notekea.feature.chat.domain.frame.FrameReason
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.FrameWords
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.loop.QuestionBeside
import app.notekea.feature.chat.domain.loop.StepRecall
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolRegistry
import app.notekea.feature.chat.domain.tools.app.ShowTools
import app.notekea.feature.chat.domain.understand.TurnRoute
import app.notekea.feature.chat.domain.understand.WorkKind

internal object TurnSetup {
    private const val MOST_LAST = 3
    private val SEARCHED = listOf(MemoryField.COUNTRY, MemoryField.LANGUAGE)

    fun ownOf(notes: Collection<NoteEntry>): List<NoteEntry> = notes.filterNot { MemoryNote.isOwn(it.file.path) }

    fun lookedOf(own: List<NoteEntry>, scope: Set<RelativePath>?): List<NoteEntry> = scope?.let { only ->
        own.filter {
            it.file.path in only
        }
    } ?: own

    fun namedOf(context: ActionContext, tools: ToolRegistry): ActionContext {
        val setsTheme = tools[ShowTools.SET_THEME] != null
        return if (setsTheme) context else context.copy(themes = emptyList())
    }

    /** What a template holds answers nothing, so a question is about one only where something points at it. */
    fun askedAmong(
        notes: Collection<NoteEntry>,
        task: TurnTask,
        templates: String,
        near: List<RelativePath>,
        remembered: List<MemoryLine>
    ): Collection<NoteEntry> {
        val said = FrameWords.of(task.own)
        val isNamed = FrameWords.of(templates.substringAfterLast('/')).any { FrameWords.holds(said, it) }
        if (isNamed) return notes

        val pointed = near + task.choices.mapNotNull { it.chosen?.note }
        val named = remembered.flatMap { it.names }

        return notes.filter { (file) ->
            !Templates().isTemplate(file.path, templates) ||
                file.path in pointed ||
                named.any { MemoryLines.isLinkTo(it.note, file.path.value) }
        }
    }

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

        return StepRecall.toolsOf(given.without(route.withheld), memory)
    }

    suspend fun frameOf(
        task: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        memory: List<MemoryLine>,
        kind: WorkKind,
        context: ActionContext,
        frames: FrameSource,
        isScoped: Boolean,
        openNote: RelativePath?
    ): TaskFrame? = frames.of(
        task,
        vaultPath,
        notes,
        memory,
        near = nearOf(context, notes, openNote),
        isChange = kind == WorkKind.ORGANIZE || kind == WorkKind.WRITE,
        today = context.today,
        isScoped = isScoped
    )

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
        }

        // Few, since an answer citing many notes would push out of the frame one the next task names.
        return (listOfNotNull(openNote) + last.take(MOST_LAST)).distinct()
    }

    fun memoryOf(remembered: List<MemoryLine>, frame: TaskFrame?): List<MemoryLine> {
        val others = frame?.others.orEmpty()

        val meant = remembered.filterNot { line ->
            line.names.any { named ->
                others.any { MemoryLines.isLinkTo(named.note, it.value) }
            }
        }

        return MemoryLines.given(meant)
    }

    /** A web query leaves the computer, so only these memory lines are given to a step that writes one. */
    fun searchingOf(request: String, memory: List<MemoryLine>): List<MemoryLine> = memory.filter { line ->
        SEARCHED.any { line.text.startsWith(it.prefix) } || line.quoted.any { MemoryLines.says(request, it) }
    }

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

    fun newNotesOf(remembered: List<MemoryLine>): String? {
        val prefix = MemoryField.NEW_NOTES.prefix
        val line = remembered.firstOrNull { it.text.startsWith(prefix) } ?: return null

        return line
            .text
            .removePrefix(prefix = prefix)
            .trim()
            .ifEmpty { null }
    }

    fun homeOf(remembered: List<MemoryLine>): String {
        val about = remembered.filter { it.section == MemorySection.ABOUT }.map { it.text }
        return about.firstOrNull { it.startsWith(MemoryField.COUNTRY.prefix) } ?: about.joinToString("\n")
    }

    fun chartsOf(context: ActionContext): Set<RelativePath> = (context.lastNotes + context.charts)
        .map { RelativePath(it) }
        .filter { it.isChart }
        .toSet()
}
