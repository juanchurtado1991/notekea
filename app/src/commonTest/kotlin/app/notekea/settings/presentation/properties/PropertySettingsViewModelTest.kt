package app.notekea.settings.presentation.properties

import app.notekea.core.notes.domain.frontmatter.KnownProperty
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
    fun `the properties of new notes, their tags and the statuses are kept as chosen, each only once`() =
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
                PropertySettingsIntent.OnStatusRemove(status = "IN PROGRESS")
            ).forEach {
                viewModel.onIntent(intent = it)
                advanceUntilIdle()
            }

            assertEquals(
                expected = PropertyPreferences(
                    newNote = setOf(KnownProperty.CREATED, KnownProperty.STATUS),
                    tags = listOf("inbox", "idea"),
                    statuses = listOf("TODO", "DONE", "Blocked")
                ),
                actual = store.kept.value
            )
        }
}
