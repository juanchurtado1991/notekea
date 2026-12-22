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
            val viewModel = PropertySettingsViewModel(store)
            advanceUntilIdle()

            listOf(
                PropertySettingsIntent.OnNewNoteToggle(KnownProperty.DUE),
                PropertySettingsIntent.OnNewNoteToggle(KnownProperty.DUE),
                PropertySettingsIntent.OnTagsChange("#inbox, idea  inbox"),
                PropertySettingsIntent.OnNewNoteToggle(KnownProperty.STATUS),
                PropertySettingsIntent.OnStatusAdd(" Blocked "),
                PropertySettingsIntent.OnStatusAdd("DONE"),
                PropertySettingsIntent.OnStatusAdd("  "),
                PropertySettingsIntent.OnStatusRemove("IN PROGRESS"),
                PropertySettingsIntent.OnStatusDefault("Blocked")
            ).forEach {
                viewModel.onIntent(it)
                advanceUntilIdle()
            }

            assertEquals(
                PropertyPreferences(
                    setOf(KnownProperty.CREATED, KnownProperty.STATUS),
                    listOf("inbox", "idea"),
                    listOf("TODO", "DONE", "Blocked"),
                    defaultStatus = "Blocked"
                ),
                store.kept.value
            )

            store.kept.value = store.kept.value.copy(statuses = listOf("TODO", "DONE"))
            assertEquals("TODO", store.kept.value.startStatus)
        }

    @Test
    fun `a custom property is made once, under a name no known property has, and removed`() = runTest(testDispatcher) {
        val viewModel = PropertySettingsViewModel(store)
        advanceUntilIdle()

        listOf(
            PropertySettingsIntent.OnCustomAdd(" assignee ", PropertyType.TEXT),
            PropertySettingsIntent.OnCustomAdd("Assignee", PropertyType.NUMBER),
            PropertySettingsIntent.OnCustomAdd("Status", PropertyType.TEXT),
            PropertySettingsIntent.OnCustomAdd("a: b", PropertyType.TEXT),
            PropertySettingsIntent.OnCustomAdd("budget", PropertyType.NUMBER),
            PropertySettingsIntent.OnCustomAdd("review", PropertyType.DATE),
            PropertySettingsIntent.OnCustomRemove("review")
        ).forEach {
            viewModel.onIntent(it)
            advanceUntilIdle()
        }

        assertEquals(
            listOf(
                CustomProperty("assignee", PropertyType.TEXT),
                CustomProperty("budget", PropertyType.NUMBER)
            ),
            store.kept.value.custom
        )
    }

    @Test
    fun `a custom property turned on for new notes starts empty, keeps the value typed, and turned off has none`() =
        runTest(testDispatcher) {
            val viewModel = PropertySettingsViewModel(store)
            advanceUntilIdle()

            val starts = listOf(
                PropertySettingsIntent.OnCustomAdd("assignee", PropertyType.TEXT),
                PropertySettingsIntent.OnCustomToggle("assignee"),
                PropertySettingsIntent.OnCustomStart("assignee", " Juan "),
                PropertySettingsIntent.OnCustomToggle("assignee")
            ).map {
                viewModel.onIntent(it)
                advanceUntilIdle()
                store.kept.value.custom
                    .single()
                    .start
            }

            assertEquals(
                listOf(null, "", "Juan", null),
                starts
            )
        }
}
