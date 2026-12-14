package app.notekea.core.notes.domain

import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.preferences.domain.FakePropertyPreferencesStore
import app.notekea.core.preferences.domain.PropertyPreferences
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A new note starts with the day it was created (the request of 2026-11-14), or with the properties chosen in
 * Settings → Properties, tags only when default ones are set (2026-12-14).
 */
class NewNoteDefaultsTest {
    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse(input = "2026-03-05T10:00:00Z")
    }

    private val defaults = NewNoteDefaults(localCalendar = FakeLocalCalendar(), clock = clock)

    @Test
    fun `a new note gets the day it was created, and tags only when switched on and some are set`() =
        runTest {
            val tagged = NewNoteDefaults(
                localCalendar = FakeLocalCalendar(),
                clock = clock,
                preferences = FakePropertyPreferencesStore(
                    preferences = PropertyPreferences(
                        newNote = setOf(KnownProperty.CREATED, KnownProperty.TAGS),
                        tags = listOf("inbox", "idea")
                    )
                )
            )

            assertEquals(
                expected = listOf(
                    "---\ncreated: 2026-03-05\n---\n# Ideas\n",
                    "---\ncreated: 2026-03-05\ntags:\n  - inbox\n  - idea\n---\n# Ideas\n"
                ),
                actual = listOf(defaults.on(text = "# Ideas\n"), tagged.on(text = "# Ideas\n"))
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

    @Test
    fun `a custom property turned on starts at its value, a date on the day the note is made`() =
        runTest {
            val custom = NewNoteDefaults(
                localCalendar = FakeLocalCalendar(),
                clock = clock,
                preferences = FakePropertyPreferencesStore(
                    preferences = PropertyPreferences(
                        newNote = emptySet(),
                        custom = listOf(
                            CustomProperty(
                                name = "assignee",
                                type = PropertyType.TEXT,
                                start = "Juan"
                            ),
                            CustomProperty(name = "budget", type = PropertyType.NUMBER, start = ""),
                            CustomProperty(name = "review", type = PropertyType.DATE, start = ""),
                            CustomProperty(name = "owner", type = PropertyType.TEXT)
                        )
                    )
                )
            )

            assertEquals(
                expected = "---\nassignee: Juan\nbudget: 0\nreview: 2026-03-05\n---\n# Ideas\n",
                actual = custom.on(text = "# Ideas\n")
            )
        }
}
