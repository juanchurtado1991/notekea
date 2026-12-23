package app.notekea.tree.presentation.tags

import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.presentation.effectsOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class TagPickerViewModelTest : ViewModelTestBase() {
    private val viewModel by lazy {
        TagPickerViewModel().apply { onIntent(TagPickerIntent.OnTagsChange(TAGS)) }
    }

    @Test
    fun `it opens on the most used tags, and typing filters them and offers a new one last`() = runTest(
        testDispatcher
    ) {
        viewModel.onIntent(TagPickerIntent.OnOpen())
        val suggested = names()
        viewModel.onIntent(TagPickerIntent.OnQueryChange("rec"))

        assertEquals(
            TAGS.take(n = 8) to
                listOf("recipe" to false, "recipe/drinks" to false, "rec" to true),
            suggested to viewModel.state.value.rows.map {
                it.name to it.isNew
            }
        )
    }

    @Test
    fun `enter adds the selected tag, a click adds its row, and closing says so`() = runTest(
        testDispatcher
    ) {
        val effects = effectsOf(viewModel)
        viewModel.onIntent(TagPickerIntent.OnOpen("weekend plan"))
        viewModel.onIntent(TagPickerIntent.OnConfirm)
        viewModel.onIntent(TagPickerIntent.OnOpen())
        viewModel.onIntent(TagPickerIntent.OnSelectionMove(-1))
        viewModel.onIntent(TagPickerIntent.OnRowClick(1))
        viewModel.onIntent(TagPickerIntent.OnOpen())
        viewModel.onIntent(TagPickerIntent.OnClose)
        runCurrent()

        assertEquals(
            listOf(
                TagPickerEffect.TagChosen("weekend-plan"),
                TagPickerEffect.TagChosen("recipe"),
                TagPickerEffect.Dismissed
            ),
            effects
        )

        assertEquals(TagPickerState(), viewModel.state.value)
    }

    @Test
    fun `tags that change while it is open leave the chosen one chosen`() = runTest(testDispatcher) {
        viewModel.onIntent(TagPickerIntent.OnOpen())
        viewModel.onIntent(TagPickerIntent.OnSelectionMove(1))
        val chosen = names()[1]
        viewModel.onIntent(TagPickerIntent.OnTagsChange(listOf("newest") + TAGS))

        assertEquals(chosen, names()[viewModel.state.value.selectedIndex])
    }

    @Test
    fun `tags that change while it is open update the rows`() = runTest(testDispatcher) {
        viewModel.onIntent(TagPickerIntent.OnOpen("lunch"))
        val before = names()
        viewModel.onIntent(TagPickerIntent.OnTagsChange(TAGS + "lunch"))

        assertEquals(
            listOf("lunch") to listOf("lunch"),
            before to names()
        )

        assertEquals(
            false,
            viewModel.state.value.rows
                .single()
                .isNew
        )
    }

    private fun names(): List<String> = viewModel.state.value.rows
        .map { it.name }

    companion object {
        private val TAGS = listOf(
            "smoke",
            "recipe",
            "crlf",
            "editor",
            "ideas",
            "markdown-extensions",
            "notekea",
            "recipe/drinks",
            "travel"
        )
    }
}
