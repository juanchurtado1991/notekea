package app.notekea.core.preferences.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.preferences.domain.CustomProperty
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsPropertyPreferencesStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settings = MapSettings()

    private fun store() = SettingsPropertyPreferencesStore(
        settings = settings,
        dispatchers = FakeAppDispatchers(dispatcher = testDispatcher)
    )

    @Test
    fun `custom properties keep the value new notes start at for the next run`() =
        runTest(context = testDispatcher) {
            val custom = listOf(
                CustomProperty(name = "assignee", type = PropertyType.TEXT, start = "Juan Pablo"),
                CustomProperty(name = "budget", type = PropertyType.NUMBER, start = ""),
                CustomProperty(name = "review", type = PropertyType.DATE)
            )

            store().update { it.copy(custom = custom) }

            assertEquals(
                expected = custom,
                actual = store().observe().first().custom
            )
        }

    @Test
    fun `default tags typed before tags had a switch stay on, and a switch turned off stays off`() =
        runTest(context = testDispatcher) {
            settings.putString(key = "properties.new_note", value = "CREATED")
            settings.putString(key = "properties.tags", value = "inbox")
            val before = store().observe().first().newNote

            store().update { it.copy(newNote = it.newNote - KnownProperty.TAGS) }

            assertEquals(
                expected = listOf(
                    setOf(KnownProperty.CREATED, KnownProperty.TAGS),
                    setOf(KnownProperty.CREATED)
                ),
                actual = listOf(before, store().observe().first().newNote)
            )
        }
}
