package app.notekea.query.data

import app.notekea.core.data.jsonOrNull
import app.notekea.query.domain.QueryCondition
import app.notekea.query.domain.QueryFilter
import app.notekea.query.domain.QueryJsonReader
import app.notekea.query.domain.QuerySort
import app.notekea.query.domain.VaultQuery
import com.ghost.serialization.Ghost

class GhostQueryJsonReader : QueryJsonReader {
    override fun read(json: String): VaultQuery? {
        val query = jsonOrNull { Ghost.deserialize<QueryJson>(json) } ?: return null

        // Dropping the filter would widen the result, matching notes it should exclude.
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
