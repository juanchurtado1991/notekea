package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.NoteFileName
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.work.Told

internal object NewNoteCheck {
    suspend fun heldOf(
        step: PlannedStep,
        checked: ActionStep,
        context: ToolContext,
        tool: String,
        earlier: PlannedStep?
    ): String? {
        if (step.kind !in ActionKind.ONE_NEW_NOTE) return null

        return clashesOf(step, checked, context, earlier).firstNotNullOfOrNull {
            toldOf(it, step, context, tool)
        }
    }

    private fun clashesOf(
        step: PlannedStep,
        checked: ActionStep,
        context: ToolContext,
        earlier: PlannedStep?
    ): List<NewNoteClash> = listOfNotNull(
        repeatedOf(step, context),
        takenOf(step, checked, context),
        secondOf(context).takeIf { earlier == null },
        namesakeOf(step, context),
        NewNoteTarget.of(step, context)?.let { NewNoteClash.OfTarget(it) }
    )

    private fun repeatedOf(step: PlannedStep, context: ToolContext): NewNoteClash? {
        if (step.kind != ActionKind.CREATE_NOTE) return null

        val name = NotePlace.of(step).name

        val (same, others) = context
            .work
            .changes
            .partition { NotePlace.of(it).name == name }

        val isGiven = context.task.given != null

        return when {
            same.any { it.kind == ActionKind.WRITE_FROM_NOTES } -> NewNoteClash.Written
            isGiven && others.any { it.kind == ActionKind.CREATE_NOTE } -> NewNoteClash.Given
            else -> null
        }
    }

    private fun takenOf(step: PlannedStep, checked: ActionStep, context: ToolContext): NewNoteClash? {
        val place = NotePlace.of(NoteFileName.pathIn(checked.title, checked.newNoteFolder))

        return context
            .notes
            .map { it.file.path }
            .firstOrNull { note ->
                val there = NotePlace.of(note)

                val isMeant = if (note in checked.notes) {
                    step[ActionField.FOLDER] == null
                } else {
                    PointedNote.isLast(note, context) && !context.isTemplate(note)
                }

                there == place || (there.name == place.name && isMeant)
            }?.let { if (it in checked.notes) NewNoteClash.OverSource(it) else NewNoteClash.Taken(it) }
    }

    private fun secondOf(context: ToolContext): NewNoteClash? = context
        .work
        .changes
        .firstOrNull { it.kind in ActionKind.ONE_NEW_NOTE }
        ?.get(ActionField.TITLE)
        ?.takeIf { context.frame?.isSeveral == false }
        ?.let { NewNoteClash.Second(it) }

    private fun namesakeOf(step: PlannedStep, context: ToolContext): NewNoteClash? {
        val name = NotePlace.of(step).name

        val isNamesake =
            step.kind == ActionKind.WRITE_FROM_NOTES &&
                !ChangeMisuse.isWritten(step[ActionField.TITLE].orEmpty(), context.task.words) &&
                context.notes.any { NotePlace.of(it.file.path).name == name }

        return if (isNamesake) NewNoteClash.Namesake else null
    }

    private suspend fun toldOf(
        clash: NewNoteClash,
        step: PlannedStep,
        context: ToolContext,
        tool: String
    ): String? = when (clash) {
        NewNoteClash.Written -> {
            "$tool: not added. The proposal writes this note already. Call propose."
        }

        NewNoteClash.Given -> {
            "$tool: not added. The text the task gives goes into one note, which the proposal holds already. Call " +
                "propose; for notes by topic, notes_from_text."
        }

        is NewNoteClash.Taken -> {
            "$tool: not added. A note \"${clash.note.bare()}\" is already there. To change it, use " +
                "${ChangeTools.append.name}, ${ChangeTools.addTask.name} or ${ChangeTools.setProperty.name} on it; " +
                "for a new note, call $tool with another title."
        }

        // The words are shown as they will read: "add a tip to pinch off…" is not "Add a note to pinch off…".
        is NewNoteClash.OverSource -> {
            "$tool: not added. \"${clash.note.bare()}\" is already there, and a new note cannot take its name. To " +
                "add text to that note, call ${ChangeTools.append.name} with it and the words as they will read " +
                "there, never what to do; to write it again, call ${ChangeTools.rewriteNote.name} with it and what " +
                "to change; for a new note, call $tool with another title."
        }

        is NewNoteClash.Second -> {
            val said = "$tool: not added yet. The proposal makes the new note \"${clash.first}\" already. If this is " +
                "that note, call $tool with its title \"${clash.first}\"; if the task asks for another note too, " +
                "call $tool again."

            said.takeIf { context.work.told.add(Told.SECOND_NOTE) }
        }

        NewNoteClash.Namesake -> {
            val said = "$tool: not added. \"${step[ActionField.TITLE]}\" is the name of a note already there, which " +
                "the task does not ask to change; give the new note a name of its own."

            said.takeIf { context.work.told.add(Told.NAMESAKE) }
        }

        is NewNoteClash.OfTarget -> {
            targetTold(clash.note, step, context, tool)
        }
    }

    private suspend fun targetTold(
        target: RelativePath,
        step: PlannedStep,
        context: ToolContext,
        tool: String
    ): String? {
        val note = target.bare()
        val isUnasked = NewNoteTarget.isChanged(target, context) && !NewNoteTarget.isNoteAsked(context)

        if (isUnasked) {
            return "$tool: not added. The request asks for no new note, only for $note, whose change is in the " +
                "proposal: call propose."
        }

        val said = "$tool: not added yet. The request changes $note, which is there: add what it asks to it with " +
            "append, or change one line of it with change_line. If it asks for a new note " +
            "\"${step[ActionField.TITLE]}\", call $tool again with it."

        return said.takeIf { context.work.told.add(Told.NEW_FOR_TARGET) }
    }
}
