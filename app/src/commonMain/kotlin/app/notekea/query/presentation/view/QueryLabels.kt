package app.notekea.query.presentation.view

import androidx.compose.runtime.Composable
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.query.domain.QueryCondition
import app.notekea.query.domain.QueryFilter
import app.notekea.query.domain.QueryParse
import app.notekea.query.domain.QueryProblem
import app.notekea.resources.Res
import app.notekea.resources.query_chip_filter
import app.notekea.resources.query_chip_folder
import app.notekea.resources.query_chip_tag
import app.notekea.resources.query_condition_after
import app.notekea.resources.query_condition_at_least
import app.notekea.resources.query_condition_at_most
import app.notekea.resources.query_condition_before
import app.notekea.resources.query_condition_contains
import app.notekea.resources.query_condition_is
import app.notekea.resources.query_condition_is_empty
import app.notekea.resources.query_condition_less_than
import app.notekea.resources.query_condition_more_than
import app.notekea.resources.query_count_many
import app.notekea.resources.query_count_one
import app.notekea.resources.query_invalid_condition
import app.notekea.resources.query_invalid_key
import app.notekea.resources.query_invalid_order
import app.notekea.resources.query_invalid_part
import org.jetbrains.compose.resources.stringResource

/** How a person reads [condition]; a folder and a tag are just "is". */
@Composable
internal fun conditionLabel(condition: QueryCondition): String = when (condition) {
    QueryCondition.IS, QueryCondition.IN_FOLDER, QueryCondition.HAS_TAG -> {
        stringResource(Res.string.query_condition_is)
    }

    QueryCondition.CONTAINS -> {
        stringResource(Res.string.query_condition_contains)
    }

    QueryCondition.MORE_THAN -> {
        stringResource(Res.string.query_condition_more_than)
    }

    QueryCondition.LESS_THAN -> {
        stringResource(Res.string.query_condition_less_than)
    }

    QueryCondition.AT_LEAST -> {
        stringResource(Res.string.query_condition_at_least)
    }

    QueryCondition.AT_MOST -> {
        stringResource(Res.string.query_condition_at_most)
    }

    QueryCondition.BEFORE -> {
        stringResource(Res.string.query_condition_before)
    }

    QueryCondition.AFTER -> {
        stringResource(Res.string.query_condition_after)
    }

    QueryCondition.IS_EMPTY -> {
        stringResource(Res.string.query_condition_is_empty)
    }
}

@Composable
internal fun filterLabel(filter: QueryFilter): String = when (filter.condition) {
    QueryCondition.IN_FOLDER -> {
        stringResource(
            resource = Res.string.query_chip_folder,
            filter.value
        )
    }

    QueryCondition.HAS_TAG -> {
        stringResource(
            resource = Res.string.query_chip_tag,
            MarkdownSyntax.tagNameOf(filter.value)
        )
    }

    else -> {
        stringResource(
            resource = Res.string.query_chip_filter,
            filter.property,
            conditionLabel(filter.condition),
            filter.value
        ).trim()
    }
}

@Composable
internal fun noteCountLabel(count: Int): String = if (count == 1) {
    stringResource(Res.string.query_count_one)
} else {
    stringResource(resource = Res.string.query_count_many, count)
}

@Composable
internal fun invalidLabel(invalid: QueryParse.Invalid): String = when (invalid.problem) {
    QueryProblem.UNKNOWN_KEY -> {
        stringResource(
            resource = Res.string.query_invalid_key,
            invalid.line
        )
    }

    QueryProblem.UNKNOWN_CONDITION -> {
        stringResource(
            resource = Res.string.query_invalid_condition,
            invalid.line
        )
    }

    QueryProblem.UNKNOWN_ORDER -> {
        stringResource(
            resource = Res.string.query_invalid_order,
            invalid.line
        )
    }

    QueryProblem.MISSING_PART -> {
        stringResource(
            resource = Res.string.query_invalid_part,
            invalid.line
        )
    }
}
