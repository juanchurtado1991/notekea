package app.notekea.feature.chat.domain.actions

data class PlannedStep(
    val kind: ActionKind,
    val fields: Map<ActionField, String> = emptyMap(),
    val notes: List<String> = emptyList(),
    val unsaid: List<String> = emptyList()
) {
    operator fun get(field: ActionField): String? = fields[field]?.trim()?.takeIf {
        it.isNotEmpty()
    }

    val section: String? get() = fields[ActionField.SECTION]

    val missing: Set<ActionField>
        get() = kind.needs.filterTo(mutableSetOf()) {
            get(field = it) == null
        }
}
