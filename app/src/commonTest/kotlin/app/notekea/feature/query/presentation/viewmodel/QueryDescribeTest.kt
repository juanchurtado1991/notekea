package app.notekea.feature.query.presentation.viewmodel

import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.feature.query.data.GhostQueryJsonReader
import app.notekea.feature.query.domain.QueryCatalog
import app.notekea.feature.query.domain.QueryCondition
import app.notekea.feature.query.domain.QueryFilter
import app.notekea.feature.query.domain.VaultQuery
import app.notekea.feature.query.domain.describe.QueryParse
import app.notekea.feature.query.domain.describe.QueryTranslation
import app.notekea.feature.query.domain.describe.TranslateQueryUseCase
import app.notekea.feature.query.domain.save.QueryYaml
import app.notekea.feature.query.presentation.model.QueryEffect
import app.notekea.feature.query.presentation.model.QueryIntent
import app.notekea.feature.query.presentation.model.QueryNotice
import app.notekea.feature.query.presentation.viewmodel.QueryTestData.rating
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
internal class QueryDescribeTest : QueryViewModelTestBase() {
    @Test
    fun `a description fills the rules with the vault's spelling, and an unknown asks which was meant`() =
        runTest(testDispatcher) {
            show()

            engine.reply = { DESCRIBED }
            viewModel.onIntent(QueryIntent.OnDescribe("books I rated 4 or more"))
            advanceUntilIdle()
            val filled = viewModel.state.value.query.filters

            engine.reply = { UNKNOWN }
            viewModel.onIntent(QueryIntent.OnDescribe("books by stars"))
            advanceUntilIdle()
            val failure = failureOf(viewModel.state.value.notice) as? QueryTranslation.UnknownProperty

            assertEquals(
                listOf(
                    QueryFilter(
                        QueryCondition.MORE_THAN,
                        "rating",
                        "3"
                    )
                ) to "stars",
                filled to failure?.property
            )
        }

    @Test
    fun `an order by a property the vault lacks asks which was meant, instead of being left out`() =
        runTest(testDispatcher) {
            show()
            engine.reply = { BY_PRICE }
            viewModel.onIntent(QueryIntent.OnDescribe("notes by price"))
            advanceUntilIdle()
            val failure = failureOf(viewModel.state.value.notice) as? QueryTranslation.UnknownProperty
            assertEquals("price", failure?.property)
        }

    @Test
    fun `a tag no note has asks which was meant, and one with tags under it is known`() = runTest(testDispatcher) {
        engine.reply = { repliedWith("has tag", "", "sience") }
        val catalog = QueryCatalog(emptyList(), emptyList(), listOf("science/physics"))
        val translate = TranslateQueryUseCase(engine, GhostQueryJsonReader())
        val unknown = translate("tagged sience", catalog, "2026-12-29")
        engine.reply = { repliedWith("has tag", "", "#science") }
        val known = translate("tagged science", catalog, "2026-12-29")

        assertEquals(
            listOf(
                QueryTranslation.UnknownTag(
                    "sience",
                    listOf("science/physics"),
                    VaultQuery(listOf(QueryFilter(QueryCondition.HAS_TAG, value = "sience")))
                ),
                QueryTranslation.Query(VaultQuery(listOf(QueryFilter(QueryCondition.HAS_TAG, value = "science"))))
            ),
            listOf(unknown, known)
        )
    }

    @Test
    fun `a test with nothing to look for is not taken for a query, and what is taken reads back the same`() =
        runTest(testDispatcher) {
            show()

            val outcomes = listOf(
                repliedWith("has tag", "", "#"),
                repliedWith("contains", "rating", ""),
                repliedWith("is", "rating", "")
            ).map { reply ->
                engine.reply = { reply }
                viewModel.onIntent(QueryIntent.OnDescribe("books"))
                advanceUntilIdle()
                val query = viewModel.state.value.query
                val isReadBack = QueryYaml().read(QueryYaml().write(query)) == QueryParse.Valid(query)
                failureOf(viewModel.state.value.notice) to isReadBack
            }

            assertEquals(
                listOf(QueryTranslation.Failed to true, QueryTranslation.Failed to true, null to true),
                outcomes
            )
        }

    @Test
    fun `no model says where to get one, and any other failure ends the filling`() = runTest(testDispatcher) {
        show()
        engine.failure = LlmError.NoModel
        viewModel.onIntent(QueryIntent.OnDescribe("books I rated 4 or more"))
        advanceUntilIdle()
        val noModel = viewModel.state.value.notice

        engine.failure = null
        engine.reply = { error("The catalog could not be read") }
        viewModel.onIntent(QueryIntent.OnDescribe("books I rated 4 or more"))
        advanceUntilIdle()

        assertEquals(
            listOf(QueryTranslation.NoModel, QueryTranslation.Failed, false),
            viewModel.state.value.let { listOf(failureOf(noModel), failureOf(it.notice), it.isDescribing) }
        )
    }

    @Test
    fun `a model that does not fit is not told as rules it could not write`() = runTest(testDispatcher) {
        show()

        val failures = listOf(LlmError.NotEnoughMemory, LlmError.ModelTooLarge).map {
            engine.failure = it
            viewModel.onIntent(QueryIntent.OnDescribe("books I rated 4 or more"))
            advanceUntilIdle()
            failureOf(viewModel.state.value.notice)
        }

        assertEquals(listOf(QueryTranslation.NotEnoughMemory, QueryTranslation.ModelTooLarge), failures)
    }

    @Test
    fun `while the model cannot answer nothing is described, and Choose a model opens its settings`() =
        runTest(testDispatcher) {
            readiness.readiness.value = ModelReadiness.NOT_ENOUGH_MEMORY
            show()
            val effects = mutableListOf<QueryEffect>()

            val collecting = launch {
                viewModel.effects.collect { effects += it }
            }

            engine.reply = { DESCRIBED }
            viewModel.onIntent(QueryIntent.OnDescribe("books I rated 4 or more"))
            viewModel.onIntent(QueryIntent.OnModelSettingsOpen)
            advanceUntilIdle()
            collecting.cancel()

            assertEquals(
                listOf(
                    ModelReadiness.NOT_ENOUGH_MEMORY,
                    0,
                    null,
                    listOf(QueryEffect.OpenModelSettings)
                ),
                viewModel.state.value.let {
                    listOf(it.model, engine.generated.size, it.notice, effects)
                }
            )
        }

    @Test
    fun `Stop leaves the rules as they were, and a wrong folder is told as a folder`() = runTest(testDispatcher) {
        show()
        engine.reply = { DESCRIBED }
        viewModel.onIntent(QueryIntent.OnDescribe("books I rated 4 or more"))
        viewModel.onIntent(QueryIntent.OnDescribeStop)
        advanceUntilIdle()
        val stopped = viewModel.state.value.query.filters to viewModel.state.value.isDescribing

        engine.reply = { IN_BOOKZ }
        viewModel.onIntent(QueryIntent.OnDescribe("notes in Bookz"))
        advanceUntilIdle()
        val failure = failureOf(viewModel.state.value.notice) as? QueryTranslation.UnknownFolder

        assertEquals((emptyList<QueryFilter>() to false) to "Bookz", stopped to failure?.folder)
    }

    private fun repliedWith(condition: String, property: String, value: String) =
        "{\"filters\":[{\"property\":\"$property\",\"condition\":\"$condition\",\"value\":\"$value\"}]}"

    private fun failureOf(notice: QueryNotice?) = (notice as? QueryNotice.NotTranslated)?.failure

    private companion object {
        const val IN_BOOKZ = "{\"filters\":[{\"property\":\"\",\"condition\":\"in folder\",\"value\":\"Bookz\"}]}"
        const val BY_PRICE = "{\"filters\":[],\"sort\":\"price\"}"
        const val DESCRIBED = "{\"filters\":[{\"property\":\"Rating\",\"condition\":\"more than\",\"value\":\"3\"}]}"
        const val UNKNOWN = "{\"filters\":[{\"property\":\"stars\",\"condition\":\"is\",\"value\":\"5\"}]}"
    }
}
