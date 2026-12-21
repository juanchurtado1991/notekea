package app.notekea.query.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** What a rule of the query's filters may be while it is edited, decided outside the composable that shows it. */
class QueryRuleDraftsTest {
    private val rating = QueryKey(name = "rating", kind = QueryValueKind.NUMBER)

    @Test
    fun `a new rule starts on a folder, then a tag, then the first property the vault has`() {
        assertEquals(
            expected = listOf(
                QueryRuleDrafts.FOLDER_RULE,
                QueryRuleDrafts.TAG_RULE,
                QueryFilter(condition = QueryCondition.IS, property = "rating"),
                QueryRuleDrafts.FOLDER_RULE
            ),
            actual = listOf(
                QueryCatalog(keys = listOf(rating), folders = listOf("Books"), tags = TAGS),
                QueryCatalog(keys = listOf(rating), tags = TAGS),
                QueryCatalog(keys = listOf(rating)),
                QueryCatalog()
            ).map { QueryRuleDrafts.newRule(catalog = it) }
        )
    }

    @Test
    fun `a rule reaches the query only with a value that fits its property, or none needed`() {
        val catalog = QueryCatalog(keys = listOf(rating))

        val rules = listOf(
            QueryFilter(condition = QueryCondition.MORE_THAN, property = "rating", value = "4"),
            QueryFilter(condition = QueryCondition.MORE_THAN, property = "rating", value = "four"),
            QueryFilter(condition = QueryCondition.IS, property = "rating", value = " "),
            QueryFilter(condition = QueryCondition.IS_EMPTY, property = "rating")
        )

        assertEquals(
            expected = listOf(true, false, false, true),
            actual = rules.map {
                QueryRuleDrafts.isWhole(
                    filter = it,
                    kind = QueryRuleDrafts.kindOf(filter = it, catalog = catalog)
                )
            }
        )
    }

    @Test
    fun `values fit their kind, and an unknown property holds text`() {
        assertEquals(
            expected = listOf(true, false, true, false, true, false, true, QueryValueKind.TEXT),
            actual = listOf(
                QueryRuleDrafts.fits(text = "2.5", kind = QueryValueKind.NUMBER),
                QueryRuleDrafts.fits(text = "2,5x", kind = QueryValueKind.NUMBER),
                QueryRuleDrafts.fits(text = "2026-12-21", kind = QueryValueKind.DATE),
                QueryRuleDrafts.fits(text = "21/12/2026", kind = QueryValueKind.DATE),
                QueryRuleDrafts.fits(text = QueryRuleDrafts.TRUE, kind = QueryValueKind.CHECKBOX),
                QueryRuleDrafts.fits(text = "yes", kind = QueryValueKind.CHECKBOX),
                QueryRuleDrafts.fits(text = "anything", kind = QueryValueKind.TEXT),
                QueryRuleDrafts.kindOf(
                    filter = QueryFilter(condition = QueryCondition.IS, property = "author"),
                    catalog = QueryCatalog(keys = listOf(rating))
                )
            )
        )
    }

    @Test
    fun `a condition changed keeps the value only when it takes one, and a folder rule has one condition`() {
        val draft = QueryFilter(condition = QueryCondition.IS, property = "rating", value = "4")

        assertEquals(
            expected = listOf(
                draft.copy(condition = QueryCondition.MORE_THAN),
                draft.copy(condition = QueryCondition.IS_EMPTY, value = ""),
                QueryValueKind.NUMBER.conditions,
                listOf(QueryCondition.IN_FOLDER)
            ),
            actual = listOf(
                QueryRuleDrafts.withCondition(draft = draft, condition = QueryCondition.MORE_THAN),
                QueryRuleDrafts.withCondition(draft = draft, condition = QueryCondition.IS_EMPTY),
                QueryRuleDrafts.conditionsOf(draft = draft, kind = QueryValueKind.NUMBER),
                QueryRuleDrafts.conditionsOf(
                    draft = QueryRuleDrafts.FOLDER_RULE,
                    kind = QueryValueKind.NUMBER
                )
            )
        )
    }

    @Test
    fun `a field is the same when it looks at the same property, or makes the same folder or tag test`() {
        val draft = QueryFilter(condition = QueryCondition.IS, property = "rating", value = "4")

        assertEquals(
            expected = listOf(true, false, true, false),
            actual = listOf(
                QueryRuleDrafts.isSameField(
                    field = QueryRuleDrafts.ruleOn(key = rating),
                    draft = draft
                ),
                QueryRuleDrafts.isSameField(field = QueryRuleDrafts.FOLDER_RULE, draft = draft),
                QueryRuleDrafts.isSameField(
                    field = QueryRuleDrafts.TAG_RULE,
                    draft = QueryRuleDrafts.TAG_RULE
                ),
                QueryRuleDrafts.isSameField(
                    field = QueryRuleDrafts.TAG_RULE,
                    draft = QueryRuleDrafts.FOLDER_RULE
                )
            )
        )
    }

    private companion object {
        val TAGS = listOf("scifi")
    }
}
