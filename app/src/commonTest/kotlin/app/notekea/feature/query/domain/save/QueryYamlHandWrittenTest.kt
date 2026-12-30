package app.notekea.feature.query.domain.save

import app.notekea.feature.query.domain.QueryCondition
import app.notekea.feature.query.domain.QueryFilter
import app.notekea.feature.query.domain.QueryProblem
import app.notekea.feature.query.domain.QuerySort
import app.notekea.feature.query.domain.VaultQuery
import app.notekea.feature.query.domain.describe.QueryParse
import kotlin.test.Test
import kotlin.test.assertEquals

class QueryYamlHandWrittenTest {
    private val yaml = QueryYaml()

    @Test
    fun `a comment after a value inside filters and sort is left out`() {
        val text =
            """
            filters:
              - property: rating # out of five
                condition: more than # strictly
                value: 3 # stars
              - property: title
                condition: is
                value: "C# notes"
            sort:
              property: rating
              order: descending # best first
            """.trimIndent()

        assertEquals(
            QueryParse.Valid(
                VaultQuery(
                    listOf(
                        QueryFilter(
                            QueryCondition.MORE_THAN,
                            "rating",
                            "3"
                        ),
                        QueryFilter(
                            QueryCondition.IS,
                            "title",
                            "C# notes"
                        )
                    ),
                    QuerySort("rating", true)
                )
            ),
            yaml.read(text)
        )
    }

    @Test
    fun `keys, conditions and orders are read whatever their case and spacing`() {
        val text =
            """
            Filters:
              - Property: Due
                Condition: Is  Empty
            SORT:
              Property: Rating
              Order: Descending
            """.trimIndent()

        assertEquals(
            QueryParse.Valid(
                VaultQuery(listOf(QueryFilter(QueryCondition.IS_EMPTY, "Due")), QuerySort("Rating", true))
            ),
            yaml.read(text)
        )
    }

    @Test
    fun `a sort written on its key's line is by that property, ascending`() {
        assertEquals(QueryParse.Valid(VaultQuery(sort = QuerySort("rating"))), yaml.read("sort: rating # lowest first"))

        assertEquals(QueryParse.Invalid(2, QueryProblem.UNKNOWN_KEY), yaml.read("sort: rating\n  order: descending"))
    }
}
