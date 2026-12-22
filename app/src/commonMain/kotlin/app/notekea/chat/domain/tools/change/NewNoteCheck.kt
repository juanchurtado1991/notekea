package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.NoteFileName
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.work.Told
import app.notekea.core.notes.domain.RelativePath

/** Whether a new note is new: what it stands against ([NewNoteClash]), each told in one place. */
internal object NewNoteCheck {
    /**
     * What [tool] says instead of adding [step], found in the vault as [checked]: the first clash still to tell; null
     * for a note that is new or any other change. [earlier] is the change it puts right.
     */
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

    // An empty note of the title of one written, or a second one for the text the task gives, which is one note's and
    // not a note of each of its lines.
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

    // The note where the new one goes: Do it would fail. Or, elsewhere, the one its name stands for: its own source,
    // with no folder named for another, or the last answer's ("agenda: …" after a meeting note makes no second one).
    // Other notes of one name in two folders are two, and a template is never the note its name stands for.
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

    // A frame of several or every means several notes; with no frame, nothing is held.
    private fun secondOf(context: ToolContext): NewNoteClash? = context
        .work
        .changes
        .firstOrNull { it.kind in ActionKind.ONE_NEW_NOTE }
        ?.get(ActionField.TITLE)
        ?.takeIf { context.frame?.isSeveral == false }
        ?.let { NewNoteClash.Second(it) }

    // "si, guárdalo" under pages on flights titled Trip to Lisbon would make a second one, and [[Trip to Lisbon]] mean
    // either.
    private fun namesakeOf(step: PlannedStep, context: ToolContext): NewNoteClash? {
        val name = NotePlace.of(step).name

        val isNamesake =
            step.kind == ActionKind.WRITE_FROM_NOTES &&
                !ChangeMisuse.isWritten(step[ActionField.TITLE].orEmpty(), context.task.words) &&
                context.notes.any { NotePlace.of(it.file.path).name == name }

        return if (isNamesake) NewNoteClash.Namesake else null
    }

    // What can never be is told each time; what the model may have meant, once.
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

        // Never how to write in it: a new meeting note named as another one had its headings appended to that one.
        is NewNoteClash.Taken -> {
            "$tool: not added. A note \"${clash.note.bare()}\" is already there. To change it, use " +
                "${ChangeTools.append.name}, ${ChangeTools.addTask.name} or ${ChangeTools.setProperty.name} on it; " +
                "for a new note, call $tool with another title."
        }

        // The words as they will read: "add a tip to pinch off…" is not appended as "Add a note to pinch off…".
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

        // Never told it could add to it: "si, guárdalo" under flight prices would go in Projects/Trip to Lisbon.
        NewNoteClash.Namesake -> {
            val said = "$tool: not added. \"${step[ActionField.TITLE]}\" is the name of a note already there, which " +
                "the task does not ask to change; give the new note a name of its own."

            said.takeIf { context.work.told.add(Told.NAMESAKE) }
        }

        is NewNoteClash.OfTarget -> {
            targetTold(clash.note, step, context, tool)
        }
    }

    // Once the note has its lines, a new one is added only when the person's words ask for it: the books added to the
    // reading list get no notes of their own, however the turn was routed.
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
