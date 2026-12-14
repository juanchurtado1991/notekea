package app.notekea.core.notes.domain

import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.preferences.domain.FakePropertyPreferencesStore
import app.notekea.core.preferences.domain.PropertyPreferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

/**
 * A new note starts with the day it was created and an empty list of tags (the request of 2026-11-14), or with the
 * properties chosen in Settings → Properties (2026-12-14).
 */
class NewNoteDefaultsTest {
    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse(input = "2026-03-05T10:00:00Z")
    }

    private val defaults = NewNoteDefaults(
        localCalendar = FakeLocalCalendar(),
        clock = clock
    )

    @Test
    fun `a new note gets the day it was created and an empty list of tags`() = runTest {
        assertEquals(
            expected = "---\ncreated: 2026-03-05\ntags: []\n---\n# Ideas\n",
            actual = defaults.on(text = "# Ideas\n")
        )
    }

    @Test
    fun `a note that brings its own properties keeps them`() = runTest {
        val clipped = "---\nsource: https://example.com\n---\n# A page\n"

        assertEquals(
            expected = clipped,
            actual = defaults.on(text = clipped)
        )
    }

    @Test
    fun `a new note gets the properties chosen in Settings, the status its first`() = runTest {
        val chosen = NewNoteDefaults(
            localCalendar = FakeLocalCalendar(),
            clock = clock,
            preferences = FakePropertyPreferencesStore(
                preferences = PropertyPreferences(
                    newNote = setOf(KnownProperty.STATUS, KnownProperty.DUE),
                    statuses = listOf("Idea", "Draft")
                )
            )
        )

        val none = NewNoteDefaults(
            localCalendar = FakeLocalCalendar(),
            clock = clock,
            preferences = FakePropertyPreferencesStore(
                preferences = PropertyPreferences(newNote = emptySet())
            )
        )

        assertEquals(
            expected = listOf("---\ndue: 2026-03-05\nstatus: Idea\n---\n# Ideas\n", "# Ideas\n"),
            actual = listOf(chosen.on(text = "# Ideas\n"), none.on(text = "# Ideas\n"))
        )
    }
}
