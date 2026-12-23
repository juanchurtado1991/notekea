package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Checks a plan against the vault before anything is done: every note, folder, template and page it names must exist (a
 * note by its name, as a person writes it; a page among those the turn read), a folder or a tag stands for its notes,
 * at most [MAX_NOTES], and every step has what its action needs. The model chose; the app decides the names.
 */
class CheckPlanUseCase {
    operator fun invoke(
        steps: List<PlannedStep>,
        notes: Collection<NoteEntry>,
        openNote: RelativePath?,
        pages: List<ReadPage> = emptyList(),
        charts: Collection<RelativePath> = emptyList()
    ): Outcome<List<ActionStep>, ActionProblem> {
        val vault = VaultNames(notes, openNote, pages, charts)

        val checked = mutableListOf<ActionStep>()

        steps.forEach { step ->
            when (val one = check(MovedInto.of(step), vault)) {
                is Outcome.Success -> {
                    checked += withOwnTask(one.value, checked, notes)
                }

                is Outcome.Failure -> {
                    return one
                }
            }
        }

        return Outcome.Success(checked.toList())
    }

    // A task to tick as the note writes it: the card shows the note's own task, and Do it finds that one alone.
    private fun withOwnTask(
        step: ActionStep,
        before: List<ActionStep>,
        notes: Collection<NoteEntry>
    ): ActionStep {
        val note = step.notes.firstOrNull()
        if (step.kind != ActionKind.COMPLETE_TASK || note == null) return step

        val match = TaskMatch.of(
            TaskMatch.tasksOf(note, notes, before),
            step.text.orEmpty()
        )

        return (match as? TaskMatch.One)?.let { step.copy(text = it.task.text.trim()) } ?: step
    }

    private fun check(step: PlannedStep, vault: VaultNames): Outcome<ActionStep, ActionProblem> {
        val missing = step.missing.firstOrNull()

        if (missing != null) {
            return Outcome.Failure(
                ActionProblem.Missing(step.kind, missing)
            )
        }

        val targets = vault.targetsOf(step)
        if (targets is Outcome.Failure) return targets
        val found = (targets as Outcome.Success).value

        val isTooMany = found.notes.size > MAX_NOTES
        if (isTooMany) return Outcome.Failure(ActionProblem.TooManyNotes(found.notes.size))

        return Outcome.Success(
            ActionStep(
                step.kind,
                found.notes,
                found.folder,
                found.target,
                found.template,
                step[ActionField.TITLE]?.let {
                    if (step.kind == ActionKind.RENAME) vault.renamedOf(it, found) else it
                },
                step[ActionField.TEXT],
                step[ActionField.LINE],
                step[ActionField.PROPERTY],
                step[ActionField.VALUE],
                step[ActionField.TAG]?.let { tagOf(it) },
                step[ActionField.DUE],
                step[ActionField.PANEL],
                step[ActionField.THEME],
                step[ActionField.REQUEST],
                step[ActionField.URL],
                found.pages,
                isTranslated = step[ActionField.TRANSLATED].toBoolean()
            )
        )
    }

    companion object {
        /** The most notes one step may cover ("tag every note in Recipes"), all listed on the card. */
        const val MAX_NOTES = 50

        /**
         * A tag as a tag list holds it: "# road trip" is `road-trip`, as a space in it breaks a scalar tag list.
         * Compared with the notes' own tags ignoring case.
         */
        fun tagOf(written: String): String = MarkdownSyntax
            .tagNameOf(
                written = written.trim(),
                isEveryMarkCut = true
            ).trim()
            .replace(StringPatterns.WHITESPACE, "-")
    }
}
