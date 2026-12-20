package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Checks a plan against the vault before anything is done (3.9): every note, folder, template and page it names must
 * exist (a note by its name, as a person writes it; a page among those the turn read), a folder or a tag stands for its
 * notes, at most [MAX_NOTES], and every step has what its action needs. The model chose; the app decides the names.
 */
class CheckPlanUseCase {
    operator fun invoke(
        steps: List<PlannedStep>,
        notes: Collection<NoteEntry>,
        openNote: RelativePath?,
        pages: List<ReadPage> = emptyList(),
        charts: Collection<RelativePath> = emptyList()
    ): Outcome<List<ActionStep>, ActionProblem> {
        val vault = VaultNames(notes = notes, openNote = openNote, pages = pages, charts = charts)

        val checked = mutableListOf<ActionStep>()

        steps.forEach { step ->
            when (val one = check(step = MovedInto.of(step = step), vault = vault)) {
                is Outcome.Success -> {
                    checked += withOwnTask(step = one.value, before = checked, notes = notes)
                }

                is Outcome.Failure -> {
                    return one
                }
            }
        }

        return Outcome.Success(value = checked.toList())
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
            tasks = TaskMatch.tasksOf(note = note, notes = notes, before = before),
            wanted = step.text.orEmpty()
        )

        return (match as? TaskMatch.One)?.let { step.copy(text = it.task.text.trim()) } ?: step
    }

    private fun check(step: PlannedStep, vault: VaultNames): Outcome<ActionStep, ActionProblem> {
        val missing = step.missing.firstOrNull()

        if (missing != null) {
            return Outcome.Failure(
                error = ActionProblem.Missing(kind = step.kind, field = missing)
            )
        }

        val targets = vault.targetsOf(step = step)
        if (targets is Outcome.Failure) return targets
        val found = (targets as Outcome.Success).value

        val isTooMany = found.notes.size > MAX_NOTES
        if (isTooMany) return Outcome.Failure(error = ActionProblem.TooManyNotes(found.notes.size))

        return Outcome.Success(
            value = ActionStep(
                kind = step.kind,
                notes = found.notes,
                folder = found.folder,
                target = found.target,
                template = found.template,
                title = step[ActionField.TITLE]?.let {
                    if (step.kind == ActionKind.RENAME) NoteFileName.renamed(title = it) else it
                },
                text = step[ActionField.TEXT],
                line = step[ActionField.LINE],
                property = step[ActionField.PROPERTY],
                value = step[ActionField.VALUE],
                tag = step[ActionField.TAG]?.let { tagOf(written = it) },
                due = step[ActionField.DUE],
                period = step[ActionField.PERIOD],
                panel = step[ActionField.PANEL],
                theme = step[ActionField.THEME],
                request = step[ActionField.REQUEST],
                url = step[ActionField.URL],
                pages = found.pages
            )
        )
    }

    companion object {
        /** The most notes one step may cover ("tag every note in Recipes"), all listed on the card. */
        const val MAX_NOTES = 50

        private val SPACES = Regex(pattern = "\\s+")

        /**
         * A tag as a tag list holds it: "# road trip" is `road-trip`, as a space in it breaks a scalar tag list.
         * Compared with the notes' own tags ignoring case.
         */
        fun tagOf(written: String): String = MarkdownSyntax
            .tagNameOf(
                written = written.trim(),
                isEveryMarkCut = true
            )
            .trim()
            .replace(regex = SPACES, replacement = "-")
    }
}
