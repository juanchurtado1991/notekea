package app.notekea.query.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.fields.NotekeaFieldFrame
import app.notekea.core.presentation.designsystem.components.fields.NotekeaPropertyField
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.query.domain.QueryCatalog
import app.notekea.query.domain.QueryCondition
import app.notekea.query.domain.QueryFilter
import app.notekea.query.domain.QueryRuleDrafts
import app.notekea.query.domain.QueryValueKind
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.model.QueryPreviewData
import app.notekea.resources.Res
import app.notekea.resources.query_add_filter
import app.notekea.resources.query_choose
import app.notekea.resources.query_filter_folder
import app.notekea.resources.query_filter_tag
import app.notekea.resources.query_no
import app.notekea.resources.query_remove_filter
import app.notekea.resources.query_value
import app.notekea.resources.query_yes
import org.jetbrains.compose.resources.stringResource

private const val POPUP_WIDTH_DP = 120

/**
 * The query's filters as rules, one a row, as a Finder smart folder writes them. A rule
 * is edited in place and reaches the query only once it is whole ([QueryRuleDrafts] decides what a rule may be);
 * [isAdding] shows a new one after the last. A value that does not fit its property is outlined in red and not taken.
 */
@Composable
internal fun QueryRules(
    filters: List<QueryFilter>,
    catalog: QueryCatalog,
    isAdding: Boolean,
    onAddingChange: (Boolean) -> Unit,
    onIntent: (QueryIntent) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        filters.forEachIndexed { index, filter ->
            QueryRule(
                catalog,
                {
                    onIntent(
                        QueryIntent.OnFilterChange(index, it)
                    )
                },
                { onIntent(QueryIntent.OnFilterRemove(index)) },
                filter,
                { onAddingChange(true) }.takeIf {
                    index == filters.lastIndex && !isAdding
                }
            )
        }

        fun addFilter(filter: QueryFilter) {
            onAddingChange(false)
            onIntent(QueryIntent.OnFilterAdd(filter))
        }

        if (isAdding) {
            QueryRule(
                catalog,
                { addFilter(it) },
                { onAddingChange(false) },
                null,
                null
            )
        }
    }
}

/** A rule: what it looks at, how, and against what, with [onAdd] after the last one. A new rule has no [filter]. */
@Composable
private fun QueryRule(
    catalog: QueryCatalog,
    onWhole: (QueryFilter) -> Unit,
    onRemove: () -> Unit,
    filter: QueryFilter?,
    onAdd: (() -> Unit)?
) {
    var draft by remember(filter) {
        mutableStateOf(filter ?: QueryRuleDrafts.newRule(catalog))
    }

    val kind = QueryRuleDrafts.kindOf(draft, catalog)

    val change = { changed: QueryFilter ->
        draft = changed

        val isReady = QueryRuleDrafts.isWhole(
            changed,
            QueryRuleDrafts.kindOf(changed, catalog)
        )

        if (changed != filter && isReady) onWhole(changed)
    }

    Row(
        Modifier.fillMaxWidth().padding(
            NotekeaDimensions.SpacingM,
            NotekeaDimensions.SpacingXs / 2
        ),
        Arrangement.spacedBy(NotekeaDimensions.SpacingXs),
        Alignment.CenterVertically
    ) {
        QueryPopup(
            fieldLabel(draft),
            fieldSections(catalog, draft, change),
            Modifier.width(POPUP_WIDTH_DP.dp)
        )

        QueryPopup(
            conditionLabel(draft.condition),
            listOf(
                conditionItems(draft, kind, change)
            ),
            Modifier.width(POPUP_WIDTH_DP.dp)
        )

        Box(Modifier.weight(1f)) {
            RuleValue(draft, kind, catalog, change)
        }

        RuleActions(onRemove, onAdd)
    }
}

/** The − of a rule and, after the last one, the + that adds another. */
@Composable
private fun RuleActions(onRemove: () -> Unit, onAdd: (() -> Unit)?) {
    NotekeaIconButton(
        NotekeaIcons.RemoveRow,
        stringResource(Res.string.query_remove_filter),
        onRemove
    )

    if (onAdd == null) {
        Spacer(Modifier.size(NotekeaDimensions.CompactControlSize))
    } else {
        NotekeaIconButton(
            NotekeaIcons.AddRow,
            stringResource(Res.string.query_add_filter),
            onAdd
        )
    }
}

@Composable
private fun fieldLabel(filter: QueryFilter): String = when (filter.condition) {
    QueryCondition.IN_FOLDER -> stringResource(Res.string.query_filter_folder)
    QueryCondition.HAS_TAG -> stringResource(Res.string.query_filter_tag)
    else -> filter.property
}

/** Folder and Tag, when the vault has any, then its properties; another one waits for its value. */
@Composable
private fun fieldSections(
    catalog: QueryCatalog,
    draft: QueryFilter,
    onChange: (QueryFilter) -> Unit
): List<List<NotekeaMenuItem>> {
    val choose = { field: QueryFilter ->
        if (!QueryRuleDrafts.isSameField(field, draft)) onChange(field)
    }

    val noteItems = listOfNotNull(
        NotekeaMenuItem(
            label = stringResource(Res.string.query_filter_folder),
            onClick = { choose(QueryRuleDrafts.FOLDER_RULE) },
            isChecked = draft.condition == QueryCondition.IN_FOLDER
        ).takeIf { catalog.folders.isNotEmpty() },
        NotekeaMenuItem(
            label = stringResource(Res.string.query_filter_tag),
            onClick = { choose(QueryRuleDrafts.TAG_RULE) },
            isChecked = draft.condition == QueryCondition.HAS_TAG
        ).takeIf { catalog.tags.isNotEmpty() }
    )

    val keyItems = catalog.keys.map { key ->
        NotekeaMenuItem(
            key.name,
            { choose(QueryRuleDrafts.ruleOn(key)) },
            isChecked = draft.property == key.name
        )
    }

    return listOf(noteItems, keyItems).filter { it.isNotEmpty() }
}

/** What the rule's kind can do; a folder or a tag can only be one. */
@Composable
private fun conditionItems(
    draft: QueryFilter,
    kind: QueryValueKind,
    onChange: (QueryFilter) -> Unit
): List<NotekeaMenuItem> {
    return QueryRuleDrafts.conditionsOf(draft = draft, kind = kind).map { condition ->
        NotekeaMenuItem(
            conditionLabel(condition),
            {
                onChange(QueryRuleDrafts.withCondition(draft, condition))
            },
            isChecked = condition == draft.condition
        )
    }
}

/** The rule's value: chosen from the vault's folders or tags, yes or no for a checkbox, or typed. */
@Composable
private fun RuleValue(
    draft: QueryFilter,
    kind: QueryValueKind,
    catalog: QueryCatalog,
    onChange: (QueryFilter) -> Unit
) {
    val choose = { value: String -> onChange(draft.copy(value = value)) }

    val choice = draft.value.ifEmpty { stringResource(Res.string.query_choose) }

    when {
        !draft.condition.needsValue -> {}

        draft.condition == QueryCondition.IN_FOLDER -> {
            ChoiceValue(
                choice,
                catalog.folders,
                draft.value,
                choose
            )
        }

        draft.condition == QueryCondition.HAS_TAG -> {
            ChoiceValue(
                choice,
                catalog.tags,
                draft.value,
                choose
            )
        }

        kind == QueryValueKind.CHECKBOX -> {
            CheckboxValue(draft.value, choose)
        }

        else -> {
            TypedValue(draft.value, kind, choose)
        }
    }
}

@Composable
private fun ChoiceValue(
    text: String,
    values: List<String>,
    chosen: String,
    onChoose: (String) -> Unit
) {
    QueryPopup(
        text,
        listOf(
            values.map {
                NotekeaMenuItem(
                    it,
                    { onChoose(it) },
                    isChecked = it == chosen
                )
            }
        ),
        Modifier.fillMaxWidth()
    )
}

@Composable
private fun CheckboxValue(value: String, onChoose: (String) -> Unit) {
    val yes = stringResource(Res.string.query_yes)
    val no = stringResource(Res.string.query_no)

    val text = when (value) {
        QueryRuleDrafts.TRUE -> yes
        QueryRuleDrafts.FALSE -> no
        else -> stringResource(Res.string.query_choose)
    }

    QueryPopup(
        text,
        listOf(
            listOf(
                NotekeaMenuItem(
                    yes,
                    { onChoose(QueryRuleDrafts.TRUE) },
                    isChecked = value == QueryRuleDrafts.TRUE
                ),
                NotekeaMenuItem(
                    no,
                    { onChoose(QueryRuleDrafts.FALSE) },
                    isChecked = value == QueryRuleDrafts.FALSE
                )
            )
        ),
        Modifier.fillMaxWidth()
    )
}

@Composable
private fun TypedValue(value: String, kind: QueryValueKind, onCommit: (String) -> Unit) {
    NotekeaFieldFrame {
        NotekeaPropertyField(
            value,
            { onCommit(it.trim()) },
            placeholder = stringResource(Res.string.query_value),
            isValid = {
                it.isBlank() || QueryRuleDrafts.fits(it.trim(), kind)
            }
        )
    }
}

@Preview
@Composable
private fun QueryRulesPreview() {
    NotekeaPreviewThemes {
        val state = QueryPreviewData.state

        QueryRules(
            state.query.filters,
            state.catalog,
            false,
            {},
            {}
        )
    }
}
