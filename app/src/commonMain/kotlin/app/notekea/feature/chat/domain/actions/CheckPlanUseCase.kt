package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.Outcome
import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.writing.ReadPage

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
            when (val one = check(step, vault)) {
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

    private fun withOwnTask(
        step: ActionStep,
        before: List<ActionStep>,
        notes: Collection<NoteEntry>
    ): ActionStep {
        val note = step.notes.firstOrNull()
        if (step.kind != ActionKind.COMPLETE_TASK || note == null) return step

        val match = TaskMatch.of(TaskMatch.tasksOf(note, notes, before), step.text.orEmpty())

        return (match as? TaskMatch.One)?.let { step.copy(text = TaskMatch.textOf(it.task)) } ?: step
    }

    private fun check(step: PlannedStep, vault: VaultNames): Outcome<ActionStep, ActionProblem> {
        val missing = step.missing.firstOrNull()

        if (missing != null) {
            return Outcome.Failure(ActionProblem.Missing(step.kind, missing))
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
                unsaid = step.unsaid,
                section = step.section
            )
        )
    }

    companion object {
        const val MAX_NOTES = 50

        fun tagOf(written: String): String = MarkdownSyntax
            .tagNameOf(written = written.trim(), isEveryMarkCut = true)
            .trim()
            .replace(StringPatterns.WHITESPACE, "-")
    }
}
