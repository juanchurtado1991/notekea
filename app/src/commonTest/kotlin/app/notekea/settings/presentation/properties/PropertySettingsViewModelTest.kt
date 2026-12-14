package app.notekea.settings.presentation.properties

import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.preferences.domain.FakePropertyPreferencesStore
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Settings → Properties: a property new notes start with turned on and off, statuses added and removed. */
@OptIn(ExperimentalCoroutinesApi::class)
class PropertySettingsViewModelTest : ViewModelTestBase() {
    private val store = FakePropertyPreferencesStore()

    @Test
    fun `the properties of new notes, their tags, the statuses and the default one are kept as chosen`() =
        runTest(testDispatcher) {
            val viewModel = PropertySettingsViewModel(store = store)
            advanceUntilIdle()

            listOf(
                PropertySettingsIntent.OnNewNoteToggle(property = KnownProperty.DUE),
                PropertySettingsIntent.OnNewNoteToggle(property = KnownProperty.DUE),
                PropertySettingsIntent.OnTagsChange(text = "#inbox, idea  inbox"),
                PropertySettingsIntent.OnNewNoteToggle(property = KnownProperty.STATUS),
                PropertySettingsIntent.OnStatusAdd(status = " Blocked "),
                PropertySettingsIntent.OnStatusAdd(status = "DONE"),
                PropertySettingsIntent.OnStatusAdd(status = "  "),
                PropertySettingsIntent.OnStatusRemove(status = "IN PROGRESS"),
                PropertySettingsIntent.OnStatusDefault(status = "Blocked")
            ).forEach {
                viewModel.onIntent(intent = it)
                advanceUntilIdle()
            }

            assertEquals(
                expected = PropertyPreferences(
                    newNote = setOf(KnownProperty.CREATED, KnownProperty.STATUS),
                    tags = listOf("inbox", "idea"),
                    statuses = listOf("TODO", "DONE", "Blocked"),
                    defaultStatus = "Blocked"
                ),
                actual = store.kept.value
            )

            store.kept.value = store.kept.value.copy(statuses = listOf("TODO", "DONE"))
            assertEquals(expected = "TODO", actual = store.kept.value.startStatus)
        }

    @Test
    fun `a custom property is made once, under a name no known property has, and removed`() =
        runTest(testDispatcher) {
            val viewModel = PropertySettingsViewModel(store = store)
            advanceUntilIdle()

            listOf(
                PropertySettingsIntent.OnCustomAdd(name = " assignee ", type = PropertyType.TEXT),
                PropertySettingsIntent.OnCustomAdd(name = "Assignee", type = PropertyType.NUMBER),
                PropertySettingsIntent.OnCustomAdd(name = "Status", type = PropertyType.TEXT),
                PropertySettingsIntent.OnCustomAdd(name = "a: b", type = PropertyType.TEXT),
                PropertySettingsIntent.OnCustomAdd(name = "budget", type = PropertyType.NUMBER),
                PropertySettingsIntent.OnCustomAdd(name = "review", type = PropertyType.DATE),
                PropertySettingsIntent.OnCustomRemove(name = "review")
            ).forEach {
                viewModel.onIntent(intent = it)
                advanceUntilIdle()
            }

            assertEquals(
                expected = listOf(
                    CustomProperty(name = "assignee", type = PropertyType.TEXT),
                    CustomProperty(name = "budget", type = PropertyType.NUMBER)
                ),
                actual = store.kept.value.custom
            )
        }

    @Test
    fun `a custom property turned on for new notes starts empty, keeps the value typed, and turned off has none`() =
        runTest(testDispatcher) {
            val viewModel = PropertySettingsViewModel(store = store)
            advanceUntilIdle()

            val starts = listOf(
                PropertySettingsIntent.OnCustomAdd(name = "assignee", type = PropertyType.TEXT),
                PropertySettingsIntent.OnCustomToggle(name = "assignee"),
                PropertySettingsIntent.OnCustomStart(name = "assignee", text = " Juan "),
                PropertySettingsIntent.OnCustomToggle(name = "assignee")
            ).map {
                viewModel.onIntent(intent = it)
                advanceUntilIdle()
                store.kept.value.custom.single().start
            }

            assertEquals(
                expected = listOf(null, "", "Juan", null),
                actual = starts
            )
        }
}
