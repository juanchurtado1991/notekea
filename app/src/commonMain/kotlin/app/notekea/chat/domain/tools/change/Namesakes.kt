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
 * person said or chose proves it, however many notes the request is of, and never that the model picked it, nor that
 * its call names them all.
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
        val candidates = candidatesOf(group, context)

        // What they answered when asked which, before all that the request says: "the work one".
        val answer = answersOf(group, context).lastOrNull()
        val picked = answer?.chosen?.note?.takeIf { it in group }
        if (picked != null) return listOf(picked)

        val typed = answer?.takeIf { it.isTyped }?.answer.orEmpty()
        val answered = FrameGroups.namedApart(typed, candidates).map { it.path }

        // Two named where one is meant are not told apart by their names: "the home one, not the work one".
        if (answered.isNotEmpty()) {
            return answered.takeIf { it.size == 1 || frame?.isSeveral == true }.orEmpty()
        }

        val isWhole = frame?.isSeveral == true && frame.notes.containsAll(group)
        if (isWhole || isOfEvery(candidates, context)) return group

        val together = named.mapNotNull { context.noteNamed(it) }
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

    /** The notes of the vault that share the bare [name]; none when only one has it. */
    fun groupOf(name: String, context: ToolContext): List<RelativePath> {
        val paths = context.sharing(name)
        return context.notes
            .map { it.file.path }
            .filter { it.isMarkdown && it.bare() in paths }
    }

    private fun isMadeNow(name: String, context: ToolContext): Boolean = context.work.changes.any { made ->
        made.kind in ActionKind.ONE_NEW_FILE && nameKeyOf(made[ActionField.TITLE].orEmpty()) == nameKeyOf(name)
    }

    /** Whether the person was asked twice which of [group] and typed their answer both times: never asked again. */
    fun isAskedEnough(group: List<RelativePath>, context: ToolContext): Boolean =
        answersOf(group, context).count { it.isTyped } >= MOST_TYPED

    // What the person answered when asked which of [group].
    private fun answersOf(group: List<RelativePath>, context: ToolContext): List<TaskPart.Answered> {
        val labels = labelsOf(group, context).values

        return context.task.newest.after
            .filterIsInstance<TaskPart.Answered>()
            .filter { part -> part.options.any { it in labels } }
    }

    // Whether a request of every note of a kind may mean all of [group]: not when it names them beside that kind, as
    // "link every recipe to Budget" does.
    private fun isOfEvery(group: List<FrameCandidates.Candidate>, context: ToolContext): Boolean {
        val frame = context.frame?.takeIf { it.isEvery } ?: return false
        val isNamed = FrameGroups.writingAnyOf(context.task.own, group).isNotEmpty()
        val isOfKind = frame.condition.isBlank() || FrameGroups.writingAnyOf(frame.condition, group).isNotEmpty()
        return !isNamed || isOfKind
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

    // The question and once more, as its buttons may have gone unseen.
    private const val MOST_TYPED = 2
}
