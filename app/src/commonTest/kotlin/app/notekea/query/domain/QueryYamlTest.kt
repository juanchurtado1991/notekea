package app.notekea.query.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class QueryYamlTest {
    private val yaml = QueryYaml()

    @Test
    fun `a query written as its block reads back the same`() {
        val query = VaultQuery(
            listOf(
                QueryFilter(QueryCondition.MORE_THAN, "rating", "3"),
                QueryFilter(QueryCondition.IN_FOLDER, value = "Books"),
                QueryFilter(QueryCondition.IS_EMPTY, "due"),
                QueryFilter(QueryCondition.IS, "status", "on: hold")
            ),
            QuerySort("rating", true),
            listOf("author", "first, last")
        )

        assertEquals(
            QueryParse.Valid(query),
            yaml.read(yaml.write(query))
        )
    }

    @Test
    fun `a property held, written as is with no value, reads back the same`() {
        val query = VaultQuery(
            listOf(
                QueryFilter(QueryCondition.IS, "rating", "")
            )
        )

        assertEquals(
            QueryParse.Valid(query),
            yaml.read(yaml.write(query))
        )
    }

    @Test
    fun `the block reads as a person would write it, comments and quotes included`() {
        val text =
            """
            # Books I liked
            filters:
              - property: "rating"
                condition: more than
                value: 3

              - condition: has tag
                value: book
            sort:
              property: rating
            columns:
              - author
              - rating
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
                        QueryFilter(QueryCondition.HAS_TAG, value = "book")
                    ),
                    QuerySort("rating"),
                    listOf("author", "rating")
                )
            ),
            yaml.read(text)
        )
    }

    @Test
    fun `numbers and dates are written as a person writes them, and text is quoted only when it must be`() {
        val query = VaultQuery(
            listOf(
                QueryFilter(QueryCondition.MORE_THAN, "rating", "3"),
                QueryFilter(
                    QueryCondition.AFTER,
                    "date",
                    "2026-10-22"
                ),
                QueryFilter(QueryCondition.IS, "status", "on: hold")
            )
        )

        assertEquals(
            """
            filters:
              - property: rating
                condition: more than
                value: 3
              - property: date
                condition: after
                value: 2026-10-22
              - property: status
                condition: is
                value: "on: hold"
            """.trimIndent(),
            yaml.write(query)
        )
    }

    @Test
    fun `a columns key with nothing under it names no column`() {
        val read = QueryYaml().read(text = "columns:") as QueryParse.Valid
        assertEquals(emptyList(), read.query.columns)
    }

    @Test
    fun `filters written on their key's line are no filters`() {
        assertEquals(
            QueryParse.Invalid(1, QueryProblem.MISSING_PART),
            QueryYaml().read("filters: rating")
        )
    }

    @Test
    fun `an order that is neither way names its line`() {
        assertEquals(
            QueryParse.Invalid(3, QueryProblem.UNKNOWN_ORDER),
            QueryYaml().read("sort:\n  property: rating\n  order: down")
        )
    }

    @Test
    fun `no columns at all stay chosen`() {
        val query = VaultQuery(columns = emptyList())

        val yaml = QueryYaml()

        assertEquals(
            QueryParse.Valid(query),
            yaml.read(yaml.write(query))
        )
    }

    @Test
    fun `an empty block is the query of every note`() {
        assertEquals(
            QueryParse.Valid(VaultQuery()),
            yaml.read("")
        )
    }

    @Test
    fun `what cannot be read names its line and why`() {
        val cases = mapOf(
            "sorted: rating" to QueryParse.Invalid(1, QueryProblem.UNKNOWN_KEY),
            "not a query" to QueryParse.Invalid(1, QueryProblem.UNKNOWN_KEY),
            "columns: [a]\nfilters:\n  - condition: about\n    property: a\n    value: b" to
                QueryParse.Invalid(3, QueryProblem.UNKNOWN_CONDITION),
            "filters:\n  - property: rating\n    condition: more than" to
                QueryParse.Invalid(2, QueryProblem.MISSING_PART),
            "filters:\n  - condition: has tag\n    value: a\n  - condition: is\n    wrong: b" to
                QueryParse.Invalid(5, QueryProblem.UNKNOWN_KEY),
            "sort:\n  order: descending" to QueryParse.Invalid(
                1,
                QueryProblem.MISSING_PART
            ),
            "sort:\n  property: a\n  by: b" to QueryParse.Invalid(
                3,
                QueryProblem.UNKNOWN_KEY
            ),
            "columns: [a]\nnot a query" to QueryParse.Invalid(
                1,
                QueryProblem.UNKNOWN_KEY
            )
        )

        assertEquals(
            cases.values.toList(),
            cases.keys.map { yaml.read(it) }
        )
    }
}
