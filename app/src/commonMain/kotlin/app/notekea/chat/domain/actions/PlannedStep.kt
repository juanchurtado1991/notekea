package app.notekea.chat.domain.actions

/**
 * One step of the plan the model writes for a request: its [kind] and the [fields] it filled, as written, before the
 * app checks them against the vault. [notes] names several notes when a step covers them (up to 50). [unsaid]: the lines
 * of an earlier text of the turn, whose place this one takes, that it no longer says.
 */
data class PlannedStep(
    val kind: ActionKind,
    val fields: Map<ActionField, String> = emptyMap(),
    val notes: List<String> = emptyList(),
    val unsaid: List<String> = emptyList()
) {
    operator fun get(field: ActionField): String? = fields[field]?.trim()?.takeIf {
        it.isNotEmpty()
    }

    /** The headings its line is under, empty above the first one; null when nothing says where it is. */
    val section: String? get() = fields[ActionField.SECTION]

    /** The fields [kind] needs that the model left empty. */
    val missing: Set<ActionField>
        get() = kind.needs.filterTo(mutableSetOf()) {
            get(field = it) == null
        }
}
