package app.notekea.query.data

import app.notekea.core.data.jsonOrNull
import app.notekea.query.domain.QueryCondition
import app.notekea.query.domain.QueryFilter
import app.notekea.query.domain.QueryJsonReader
import app.notekea.query.domain.QuerySort
import app.notekea.query.domain.VaultQuery
import com.ghost.serialization.Ghost

/** A filter with a condition the query tab does not have fails the whole query. */
class GhostQueryJsonReader : QueryJsonReader {
    override fun read(json: String): VaultQuery? {
        val query = jsonOrNull { Ghost.deserialize<QueryJson>(json) } ?: return null

        // Leaving the filter out would widen the result: the notes it should have kept out would match.
        val filters = query.filters.map { filter ->
            QueryFilter(
                QueryCondition.of(filter.condition) ?: return null,
                filter.property.trim(),
                filter.value.trim()
            )
        }

        return VaultQuery(
            filters,
            query
                .sort
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { QuerySort(it, query.descending) }
        )
    }
}
