package app.notekea.query.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** What a rule of the query's filters may be while it is edited, decided outside the composable that shows it. */
class QueryRuleDraftsTest {
    private val rating = QueryKey("rating", QueryValueKind.NUMBER)

    @Test
    fun `a new rule starts on a folder, then a tag, then the first property the vault has`() {
        assertEquals(
            listOf(
                QueryRuleDrafts.FOLDER_RULE,
                QueryRuleDrafts.TAG_RULE,
                QueryFilter(QueryCondition.IS, "rating"),
                QueryRuleDrafts.FOLDER_RULE
            ),
            listOf(
                QueryCatalog(listOf(rating), listOf("Books"), TAGS),
                QueryCatalog(listOf(rating), tags = TAGS),
                QueryCatalog(listOf(rating)),
                QueryCatalog()
            ).map { QueryRuleDrafts.newRule(it) }
        )
    }

    @Test
    fun `a rule reaches the query only with a value that fits its property, or none needed`() {
        val catalog = QueryCatalog(listOf(rating))

        val rules = listOf(
            QueryFilter(QueryCondition.MORE_THAN, "rating", "4"),
            QueryFilter(QueryCondition.MORE_THAN, "rating", "four"),
            QueryFilter(QueryCondition.IS, "rating", " "),
            QueryFilter(QueryCondition.IS_EMPTY, "rating")
        )

        assertEquals(
            listOf(true, false, false, true),
            rules.map {
                QueryRuleDrafts.isWhole(
                    it,
                    QueryRuleDrafts.kindOf(it, catalog)
                )
            }
        )
    }

    @Test
    fun `values fit their kind, and an unknown property holds text`() {
        assertEquals(
            listOf(true, false, true, false, true, false, true, QueryValueKind.TEXT),
            listOf(
                QueryRuleDrafts.fits("2.5", QueryValueKind.NUMBER),
                QueryRuleDrafts.fits("2,5x", QueryValueKind.NUMBER),
                QueryRuleDrafts.fits("2026-12-21", QueryValueKind.DATE),
                QueryRuleDrafts.fits("21/12/2026", QueryValueKind.DATE),
                QueryRuleDrafts.fits(QueryRuleDrafts.TRUE, QueryValueKind.CHECKBOX),
                QueryRuleDrafts.fits("yes", QueryValueKind.CHECKBOX),
                QueryRuleDrafts.fits("anything", QueryValueKind.TEXT),
                QueryRuleDrafts.kindOf(
                    QueryFilter(QueryCondition.IS, "author"),
                    QueryCatalog(listOf(rating))
                )
            )
        )
    }

    @Test
    fun `a condition changed keeps the value only when it takes one, and a folder rule has one condition`() {
        val draft = QueryFilter(QueryCondition.IS, "rating", "4")

        assertEquals(
            listOf(
                draft.copy(QueryCondition.MORE_THAN),
                draft.copy(QueryCondition.IS_EMPTY, value = ""),
                QueryValueKind.NUMBER.conditions,
                listOf(QueryCondition.IN_FOLDER)
            ),
            listOf(
                QueryRuleDrafts.withCondition(draft, QueryCondition.MORE_THAN),
                QueryRuleDrafts.withCondition(draft, QueryCondition.IS_EMPTY),
                QueryRuleDrafts.conditionsOf(draft, QueryValueKind.NUMBER),
                QueryRuleDrafts.conditionsOf(
                    QueryRuleDrafts.FOLDER_RULE,
                    QueryValueKind.NUMBER
                )
            )
        )
    }

    @Test
    fun `a field is the same when it looks at the same property, or makes the same folder or tag test`() {
        val draft = QueryFilter(QueryCondition.IS, "rating", "4")

        assertEquals(
            listOf(true, false, true, false),
            listOf(
                QueryRuleDrafts.isSameField(
                    QueryRuleDrafts.ruleOn(rating),
                    draft
                ),
                QueryRuleDrafts.isSameField(QueryRuleDrafts.FOLDER_RULE, draft),
                QueryRuleDrafts.isSameField(
                    QueryRuleDrafts.TAG_RULE,
                    QueryRuleDrafts.TAG_RULE
                ),
                QueryRuleDrafts.isSameField(
                    QueryRuleDrafts.TAG_RULE,
                    QueryRuleDrafts.FOLDER_RULE
                )
            )
        )
    }

    private companion object {
        val TAGS = listOf("scifi")
    }
}
