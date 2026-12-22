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
        settings,
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `custom properties keep the value new notes start at for the next run`() = runTest(testDispatcher) {
        val custom = listOf(
            CustomProperty("assignee", PropertyType.TEXT, "Juan Pablo"),
            CustomProperty("budget", PropertyType.NUMBER, ""),
            CustomProperty("review", PropertyType.DATE)
        )

        store().update { it.copy(custom = custom) }

        assertEquals(
            custom,
            store().observe().first().custom
        )
    }

    @Test
    fun `default tags typed before tags had a switch stay on, and a switch turned off stays off`() =
        runTest(testDispatcher) {
            settings.putString("properties.new_note", "CREATED")
            settings.putString("properties.tags", "inbox")
            val before = store().observe().first().newNote

            store().update { it.copy(it.newNote - KnownProperty.TAGS) }

            assertEquals(
                listOf(
                    setOf(KnownProperty.CREATED, KnownProperty.TAGS),
                    setOf(KnownProperty.CREATED)
                ),
                listOf(before, store().observe().first().newNote)
            )
        }
}
