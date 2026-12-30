package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.frame.FrameCandidates
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameGroups
import app.notekea.feature.chat.domain.frame.FrameOffer
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.TaskPart

internal object Namesakes {
    class Doubt(val name: String, val group: List<RelativePath>, val meant: List<RelativePath>)

    fun namedBy(call: ToolCall): List<String> {
        val target = if (call.name == ChangeTools.link.name) call.text(ActionField.TARGET.written) else ""
        return (call.list(ActionField.NOTES.written) + call.text(ActionField.NOTE.written) + target)
            .filter { it.isNotEmpty() }
    }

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

    fun meantOf(
        group: List<RelativePath>,
        context: ToolContext,
        named: Collection<String> = emptyList()
    ): List<RelativePath> {
        val frame = context.frame
        val candidates = candidatesOf(group, context)

        val answer = answersOf(group, context).lastOrNull()
        val picked = answer?.chosen?.note?.takeIf { it in group }
        if (picked != null) return listOf(picked)

        val typed = answer?.takeIf { it.isTyped }?.answer.orEmpty()
        val answered = FrameGroups.namedApart(typed, candidates).map { it.path }

        if (answered.isNotEmpty()) {
            return answered.takeIf { it.size == 1 || frame?.isSeveral == true }.orEmpty()
        }

        val isWhole = frame?.isSeveral == true && frame.notes.containsAll(group)
        if (isWhole || isOfEvery(candidates, context)) return group

        val together = named.mapNotNull { context.noteNamed(it) }
        val told = FrameGroups.namedApart(context.task.text, candidates).map { it.path }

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

    fun groupOf(name: String, context: ToolContext): List<RelativePath> {
        val paths = context.sharing(name)
        return context.notes
            .map { it.file.path }
            .filter { it.isMarkdown && it.bare() in paths }
    }

    private fun isMadeNow(name: String, context: ToolContext): Boolean = context.work.changes.any { made ->
        made.kind in ActionKind.ONE_NEW_FILE && nameKeyOf(made[ActionField.TITLE].orEmpty()) == nameKeyOf(name)
    }

    fun isAskedEnough(group: List<RelativePath>, context: ToolContext): Boolean =
        answersOf(group, context).count { it.isTyped } >= MOST_TYPED

    private fun answersOf(group: List<RelativePath>, context: ToolContext): List<TaskPart.Answered> =
        context.task.answersOn(group.map { Chosen(it) })

    private fun isOfEvery(group: List<FrameCandidates.Candidate>, context: ToolContext): Boolean {
        val frame = context.frame?.takeIf { it.isEvery } ?: return false
        val isNamed = FrameGroups.writingAnyOf(context.task.own, group).isNotEmpty()
        val isOfKind = frame.condition.isBlank() || FrameGroups.writingAnyOf(frame.condition, group).isNotEmpty()
        return !isNamed || isOfKind
    }

    private fun isKept(note: RelativePath, group: List<RelativePath>, context: ToolContext): Boolean =
        context.remembered.flatMap { it.names }.any { name ->
            val led = group.filter { MemoryLines.isLinkTo(name.note, it.value) }
            led.singleOrNull() == note && MemoryLines.says(context.task.text, name.said)
        }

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

    private const val MOST_TYPED = 2
}
