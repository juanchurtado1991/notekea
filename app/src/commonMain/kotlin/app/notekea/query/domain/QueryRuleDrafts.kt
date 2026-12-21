package app.notekea.query.domain

import app.notekea.core.domain.time.MomentFormat

/**
 * What the query's filters decide while a rule is edited, a row at a time: where a new rule starts, what its field,
 * condition and value may be, and when it is whole enough to reach the query, so the table never runs on half a rule.
 */
object QueryRuleDrafts {
    /** A checkbox's values, as a rule tests them. */
    const val TRUE = "true"
    const val FALSE = "false"

    /** The rule on a note's folder, and the one on its tags. */
    val FOLDER_RULE = QueryFilter(condition = QueryCondition.IN_FOLDER)
    val TAG_RULE = QueryFilter(condition = QueryCondition.HAS_TAG)

    /** Where a rule starts: on the first of Folder, Tag and the properties that the vault has any of. */
    fun newRule(catalog: QueryCatalog): QueryFilter {
        val key = catalog.keys.firstOrNull()

        return when {
            catalog.folders.isNotEmpty() -> FOLDER_RULE
            catalog.tags.isNotEmpty() -> TAG_RULE
            key != null -> ruleOn(key = key)
            else -> FOLDER_RULE
        }
    }

    /** A rule on the property [key], with the first test its kind allows. */
    fun ruleOn(key: QueryKey): QueryFilter = QueryFilter(
        condition = key.kind.conditions.first(),
        property = key.name
    )

    /** What [filter]'s property holds across the vault; text when the vault does not know it. */
    fun kindOf(filter: QueryFilter, catalog: QueryCatalog): QueryValueKind = catalog
        .keys
        .firstOrNull { it.name == filter.property }
        ?.kind ?: QueryValueKind.TEXT

    /** Whether [field] looks at what [draft] looks at: the same property, or the same folder or tag test. */
    fun isSameField(field: QueryFilter, draft: QueryFilter): Boolean =
        if (field.condition.needsProperty) {
            field.property == draft.property
        } else {
            field.condition == draft.condition
        }

    /** The tests [draft] can make: its kind's for a property, while a folder or a tag can only be one. */
    fun conditionsOf(draft: QueryFilter, kind: QueryValueKind): List<QueryCondition> =
        if (draft.condition.needsProperty) kind.conditions else listOf(draft.condition)

    /** [draft] testing by [condition], its value kept only when the new test takes one. */
    fun withCondition(draft: QueryFilter, condition: QueryCondition): QueryFilter = draft.copy(
        condition = condition,
        value = draft.value.takeIf { condition.needsValue }.orEmpty()
    )

    /** Whether [filter] can reach the query: it needs no value, or has one that fits its property's [kind]. */
    fun isWhole(filter: QueryFilter, kind: QueryValueKind): Boolean =
        !filter.condition.needsValue ||
            (filter.value.isNotBlank() && fits(text = filter.value, kind = kind))

    /** Whether [text] is a value of [kind]: a number, an ISO date, or a checkbox's true or false. */
    fun fits(text: String, kind: QueryValueKind): Boolean = when (kind) {
        QueryValueKind.NUMBER -> {
            text.toDoubleOrNull() != null
        }

        QueryValueKind.DATE -> {
            MomentFormat().parseDate(text = text, pattern = MomentFormat.ISO_DATE) != null
        }

        QueryValueKind.CHECKBOX -> {
            text == TRUE || text == FALSE
        }

        QueryValueKind.TEXT -> {
            true
        }
    }
}
