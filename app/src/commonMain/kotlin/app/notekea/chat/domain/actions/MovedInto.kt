package app.notekea.chat.domain.actions

/**
 * A move of named notes whose folder came under folder, not target ("move Pancakes and Arepas, folder Archive"): that
 * folder is where they go, rather than the move failing for a missing target.
 */
internal object MovedInto {
    fun of(step: PlannedStep): PlannedStep {
        val folder = step[ActionField.FOLDER]
        val isNamed = step[ActionField.NOTE] != null || step.notes.isNotEmpty()

        val isInto =
            step.kind == ActionKind.MOVE &&
                step[ActionField.TARGET] == null &&
                folder != null &&
                isNamed

        if (!isInto) return step

        val target = ActionField.TARGET to folder.orEmpty()

        return step.copy(fields = step.fields - ActionField.FOLDER + target)
    }
}
