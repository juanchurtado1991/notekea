package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameGroups
import app.notekea.chat.domain.frame.FrameOffer
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TaskPart
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/**
 * The one rule of which of several notes of one name a request means (Home/Budget 2026, Work/Budget 2026): what the
 * person said or chose proves it, however many notes the request is of, and never that the model picked it.
 */
internal object Namesakes {
    /** A note called [name], one of the [group] that share it, that is none of those [meant]: empty, nothing says. */
    class Doubt(val name: String, val group: List<RelativePath>, val meant: List<RelativePath>)

    /** The notes [call] changes, or links to, as it names them. */
    fun namedBy(call: ToolCall): List<String> {
        val target = if (call.name == ChangeTools.link.name) call.text(ActionField.TARGET.written) else ""
        return (call.list(ActionField.NOTES.written) + call.text(ActionField.NOTE.written) + target)
            .filter { it.isNotEmpty() }
    }

    /**
     * The doubt about [name], one of those [named] together; null when no other note has it, or it is one the request
     * means. A bare name is told its whole path instead, when one is meant.
     */
    fun doubtOf(name: String, named: Collection<String>, context: ToolContext): Doubt? {
        val path = context.noteNamed(name)
        val group = groupOf(path?.nameWithoutExtension ?: name, context)
        val isNew = '/' !in name && isMadeNow(name, context)
        if (group.isEmpty() || isNew) return null

        val meant = meantOf(group, context, named)
        val isTold = '/' !in name && path !in group.filter { it.folder.isRoot }
        val isSettled = path in meant || (isTold && meant.isNotEmpty())
        return if (isSettled) null else Doubt(RelativePath(name).nameWithoutExtension, group, meant)
    }

    /** Those of [group], notes of one name, the request means; [named] are the notes a call names together. */
    fun meantOf(
        group: List<RelativePath>,
        context: ToolContext,
        named: Collection<String> = emptyList()
    ): List<RelativePath> {
        val frame = context.frame
        val together = named.mapNotNull { context.noteNamed(it) }
        val isWhole = frame?.isSeveral == true && (frame.notes.containsAll(group) || together.containsAll(group))
        if (isWhole || frame?.isEvery == true || isAnswered(group, context)) return group

        val candidates = candidatesOf(group, context)
        val told = FrameGroups.namedApart(context.task.text, candidates).map { it.path }

        // A line chosen or found is of the note it is in: it says nothing of a line in another.
        fun isOf(note: RelativePath, isLine: Boolean) =
            !isLine || together.isEmpty() || note in together

        val chosen = context.task.choices
            .mapNotNull { it.chosen }
            .filter { isOf(it.note, it.entry != null) }
            .map { it.note }

        val settled = frame
            ?.meant
            ?.takeIf { isOf(it, frame.isOfLine) && (!frame.isGuessed || it == context.openNote) }

        val said = told + chosen + context.work.settled + listOfNotNull(settled)

        return group
            .filter { it in said || isKept(it, group, context) }
            .ifEmpty { listOfNotNull(group.singleOrNull { isTalkedOf(it, context) }) }
    }

    /** The question of which of the notes of [doubt] is meant. */
    fun frameOf(doubt: Doubt, context: ToolContext): TaskFrame {
        val offered = FrameOffer.of(doubt.group, context.today?.iso) { it.bare() }

        return TaskFrame(
            offered.map { FrameTarget(it, isCut = offered.size < doubt.group.size) },
            FrameCount.ONE,
            offered,
            doubt.name,
            labels = labelsOf(doubt.group, context)
        )
    }

    private fun groupOf(name: String, context: ToolContext): List<RelativePath> {
        val paths = context.sharing(name)
        return context.notes
            .map { it.file.path }
            .filter { it.isMarkdown && it.bare() in paths }
    }

    private fun isMadeNow(name: String, context: ToolContext): Boolean = context.work.changes.any { made ->
        made.kind in ActionKind.ONE_NEW_FILE && nameKeyOf(made[ActionField.TITLE].orEmpty()) == nameKeyOf(name)
    }

    // The person was asked which and wrote something else than an option: what it says is the model's to read, and they
    // are not asked again.
    private fun isAnswered(group: List<RelativePath>, context: ToolContext): Boolean {
        val labels = labelsOf(group, context).values

        return context.task.newest.after
            .filterIsInstance<TaskPart.Answered>()
            .any { part -> part.isTyped && part.options.any { it in labels } }
    }

    // A name of the memory the request says leads to [note], and to none of its namesakes.
    private fun isKept(note: RelativePath, group: List<RelativePath>, context: ToolContext): Boolean =
        context.remembered.flatMap { it.names }.any { name ->
            val led = group.filter { MemoryLines.isLinkTo(name.note, it.value) }
            led.singleOrNull() == note && MemoryLines.says(context.task.text, name.said)
        }

    // The note open, or one the last answer or the card still waiting is of.
    private fun isTalkedOf(note: RelativePath, context: ToolContext): Boolean =
        note == context.openNote ||
            note.bare() in context.lastNotes ||
            context.waiting.any { note in it.notes }

    private fun labelsOf(group: List<RelativePath>, context: ToolContext): Map<RelativePath, String> =
        candidatesOf(group, context).associate { it.path to FrameCandidates.optionOf(it) }

    private fun candidatesOf(group: List<RelativePath>, context: ToolContext): List<FrameCandidates.Candidate> =
        context.notes
            .filter { it.file.path in group }
            .map { note ->
                val called = listOfNotNull(note.metadata.title) + note.metadata.aliases
                FrameCandidates.Candidate(note.file.path, "", emptyList(), title = called.joinToString(" "))
            }
}
