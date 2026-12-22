package app.notekea.query.presentation

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.query.domain.BoardCard
import app.notekea.query.domain.BoardColumn
import app.notekea.query.domain.QueryCondition
import app.notekea.query.domain.QueryFilter
import app.notekea.query.domain.QueryResult
import app.notekea.query.domain.VaultQuery
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.model.QueryPreviewData
import app.notekea.query.presentation.model.QueryState
import app.notekea.query.presentation.model.QueryView
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Kanban tab, its board, its query and table, and the query blocks on screen. */
@OptIn(ExperimentalTestApi::class)
class QueryContentTest {
    private fun ComposeUiTest.showRules(
        state: QueryState,
        intents: MutableList<QueryIntent>
    ) = setContent {
        NotekeaTheme(false) {
            QueryContent(
                state,
                { intents += it },
                null
            )
        }
    }

    private fun ComposeUiTest.typeValue(from: String, to: String) {
        onNode(matcher = hasSetTextAction() and hasText(from)).run {
            performClick()
            performTextReplacement(to)
        }

        onNode(matcher = hasSetTextAction() and hasText(to)).performKeyInput {
            pressKey(Key.Enter)
        }

        waitForIdle()
    }

    @Test
    fun `a rule's value changes its filter`() = runComposeUiTest {
        val intents = mutableListOf<QueryIntent>()

        showRules(QueryPreviewData.state, intents)

        typeValue("3", "4")

        assertEquals(
            listOf<QueryIntent>(
                QueryIntent.OnFilterChange(
                    1,
                    QueryPreviewData.ratingFilter.copy(value = "4")
                )
            ),
            intents
        )
    }

    @Test
    fun `a value that does not fit the property is refused`() = runComposeUiTest {
        val intents = mutableListOf<QueryIntent>()
        showRules(QueryPreviewData.state, intents)
        typeValue("3", "high")
        assertEquals(emptyList(), intents)
    }

    @Test
    fun `a new rule reaches the query only with its value`() = runComposeUiTest {
        val state = QueryPreviewData.state.copy(VaultQuery())
        val intents = mutableListOf<QueryIntent>()

        showRules(state, intents)

        onNodeWithText("Filters").performClick()
        onNodeWithText("Add filter").performClick()
        waitForIdle()
        onNodeWithText("Notes matching all of these").assertExists()

        assertEquals(emptyList(), intents)

        onNodeWithText("Choose…").performClick()
        waitForIdle()
        onNodeWithText("Books").performClick()
        waitForIdle()

        assertEquals(
            listOf<QueryIntent>(
                QueryIntent.OnFilterAdd(
                    QueryFilter(QueryCondition.IN_FOLDER, value = "Books")
                )
            ),
            intents
        )
    }

    @Test
    fun `a vault with no folders starts a rule on what it has`() = runComposeUiTest {
        val state = QueryPreviewData.state.copy(
            VaultQuery(),
            catalog = QueryPreviewData.state.catalog.copy(folders = emptyList(), tags = emptyList())
        )

        showRules(state, mutableListOf())

        onNodeWithText("Filters").performClick()
        onNodeWithText("Add filter").performClick()
        waitForIdle()

        onNodeWithText("Value").assertExists()
        onNodeWithText("Folder").assertDoesNotExist()
    }

    @Test
    fun `the foot says how many of the vault's notes were found`() = runComposeUiTest {
        showRules(QueryPreviewData.state, mutableListOf())
        onNodeWithText("1 of 40 notes").assertExists()
    }

    @Test
    fun `a name opens its note, and the note beside the tab can keep the query`() = runComposeUiTest {
        val intents = mutableListOf<QueryIntent>()
        val note = RelativePath("Books/Reading list.md")

        setContent {
            NotekeaTheme(false) {
                QueryContent(
                    QueryPreviewData.state.copy(view = QueryView.TABLE),
                    { intents += it },
                    note
                )
            }
        }

        onNodeWithText("Dune").performClick()
        onNodeWithText("Save in Reading list").performClick()
        waitForIdle()

        assertEquals(
            listOf(
                QueryIntent.OnNoteOpen(RelativePath("Books/Dune.md")),
                QueryIntent.OnSave(note)
            ),
            intents
        )
    }

    @Test
    fun `no match says so, and a property no note has is named`() = runComposeUiTest {
        val state = QueryPreviewData.state.copy(
            QueryPreviewData.state.query.copy(
                listOf(
                    QueryFilter(QueryCondition.IS, "mood", "calm")
                )
            ),
            QueryResult(unknown = listOf("mood")),
            view = QueryView.TABLE
        )

        setContent {
            NotekeaTheme(false) {
                QueryContent(state, {}, null)
            }
        }

        onNodeWithText("No notes match these filters").assertExists()
        onNodeWithText("No note has the property mood.").assertExists()
    }

    @Test
    fun `the board shows a column per status, a card opens its note, and New note starts one there`() =
        runComposeUiTest {
            val intents = mutableListOf<QueryIntent>()
            val dune = RelativePath("Books/Dune.md")

            val state = QueryPreviewData.state.copy(
                board = listOf(
                    BoardColumn("TODO", listOf(BoardCard(dune))),
                    BoardColumn("DONE", emptyList())
                )
            )

            showRules(state, intents)

            onNodeWithText("DONE").assertExists()
            onNodeWithText("Dune").performClick()
            onAllNodesWithText(text = "New note")[1].performClick()
            waitForIdle()

            assertEquals(
                listOf(
                    QueryIntent.OnNoteOpen(dune),
                    QueryIntent.OnCardAdd("DONE", "Untitled")
                ),
                intents
            )
        }

    @Test
    fun `a card's property changes in place, without opening its note`() = runComposeUiTest {
        val intents = mutableListOf<QueryIntent>()
        val dune = RelativePath("Books/Dune.md")

        val assignee = NoteProperty(
            "assignee",
            PropertyValue.Text("Juan")
        )

        val state = QueryPreviewData.state.copy(
            board = listOf(
                BoardColumn(
                    "TODO",
                    listOf(BoardCard(dune, listOf(assignee)))
                )
            )
        )

        showRules(state, intents)
        onNodeWithText("assignee").assertExists()
        typeValue("Juan", "Ana")

        assertEquals(
            listOf<QueryIntent>(
                QueryIntent.OnCellChange(
                    dune,
                    assignee.copy(value = PropertyValue.Text("Ana"))
                )
            ),
            intents
        )
    }

    @Test
    fun `while a description becomes rules, a moving bar says so`() = runComposeUiTest {
        showRules(
            QueryPreviewData.state.copy(isDescribing = true),
            mutableListOf()
        )

        // Not the Stop button, which says the same.
        val filling = hasContentDescription(value = "Filling the rules…") and !hasClickAction()
        onNode(filling).assertExists()
    }

    @Test
    fun `a block that is no query names the line, above its YAML`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                QueryBlock(
                    "sorted: rating",
                    "```query\nsorted: rating\n```",
                    0,
                    { QueryResult() },
                    {},
                    null
                )
            }
        }

        onNodeWithText("This query can't be read").assertExists()

        onNodeWithText(
            "Line 1: a query holds only filters, sort and columns."
        ).assertExists()
    }
}
