package app.notekea.feature.query.domain

import app.notekea.core.common.time.CalendarDate

object QueryRuleDrafts {
    const val TRUE = "true"
    const val FALSE = "false"

    val FOLDER_RULE = QueryFilter(QueryCondition.IN_FOLDER)
    val TAG_RULE = QueryFilter(QueryCondition.HAS_TAG)

    fun newRule(catalog: QueryCatalog): QueryFilter {
        val key = catalog.keys.firstOrNull()

        return when {
            catalog.folders.isNotEmpty() -> FOLDER_RULE
            catalog.tags.isNotEmpty() -> TAG_RULE
            key != null -> ruleOn(key)
            else -> FOLDER_RULE
        }
    }

    fun ruleOn(key: QueryKey): QueryFilter = QueryFilter(key.kind.conditions.first(), key.name)

    fun kindOf(filter: QueryFilter, catalog: QueryCatalog): QueryValueKind = catalog
        .keys
        .firstOrNull { it.name == filter.property }
        ?.kind ?: QueryValueKind.TEXT

    fun isSameField(field: QueryFilter, draft: QueryFilter): Boolean = if (field.condition.needsProperty) {
        field.property == draft.property
    } else {
        field.condition == draft.condition
    }

    fun conditionsOf(draft: QueryFilter, kind: QueryValueKind): List<QueryCondition> =
        if (draft.condition.needsProperty) kind.conditions else listOf(draft.condition)

    fun withCondition(draft: QueryFilter, condition: QueryCondition): QueryFilter = draft.copy(
        condition,
        value = draft.value.takeIf { condition.needsValue }.orEmpty()
    )

    fun isWhole(filter: QueryFilter, kind: QueryValueKind): Boolean = !filter.condition.needsValue ||
        (filter.value.isNotBlank() && fits(filter.value, kind))

    fun fits(text: String, kind: QueryValueKind): Boolean = when (kind) {
        QueryValueKind.NUMBER -> {
            text.toDoubleOrNull() != null
        }

        QueryValueKind.DATE -> {
            CalendarDate.ofExactIso(text) != null
        }

        QueryValueKind.CHECKBOX -> {
            text == TRUE || text == FALSE
        }

        QueryValueKind.TEXT -> {
            true
        }
    }
}
