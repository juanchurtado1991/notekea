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
        override fun now(): Instant = Instant.parse("2026-03-05T10:00:00Z")
    }

    private val defaults = NewNoteDefaults(FakeLocalCalendar(), clock)

    @Test
    fun `a new note gets the day it was created, and tags only when switched on and some are set`() = runTest {
        val tagged = NewNoteDefaults(
            FakeLocalCalendar(),
            clock,
            FakePropertyPreferencesStore(
                PropertyPreferences(
                    setOf(KnownProperty.CREATED, KnownProperty.TAGS),
                    listOf("inbox", "idea")
                )
            )
        )

        assertEquals(
            listOf(
                "---\ncreated: 2026-03-05\n---\n# Ideas\n",
                "---\ncreated: 2026-03-05\ntags:\n  - inbox\n  - idea\n---\n# Ideas\n"
            ),
            listOf(defaults.on("# Ideas\n"), tagged.on("# Ideas\n"))
        )
    }

    @Test
    fun `a note that brings its own properties keeps them`() = runTest {
        val clipped = "---\nsource: https://example.com\n---\n# A page\n"

        assertEquals(
            clipped,
            defaults.on(clipped)
        )
    }

    @Test
    fun `a new note gets the properties chosen in Settings, the status its first`() = runTest {
        val chosen = NewNoteDefaults(
            FakeLocalCalendar(),
            clock,
            FakePropertyPreferencesStore(
                PropertyPreferences(
                    setOf(KnownProperty.STATUS, KnownProperty.DUE),
                    statuses = listOf("Idea", "Draft")
                )
            )
        )

        val none = NewNoteDefaults(
            FakeLocalCalendar(),
            clock,
            FakePropertyPreferencesStore(
                PropertyPreferences(emptySet())
            )
        )

        assertEquals(
            listOf("---\ndue: 2026-03-05\nstatus: Idea\n---\n# Ideas\n", "# Ideas\n"),
            listOf(chosen.on("# Ideas\n"), none.on("# Ideas\n"))
        )
    }

    @Test
    fun `a custom property turned on starts at its value, a date on the day the note is made`() = runTest {
        val custom = NewNoteDefaults(
            FakeLocalCalendar(),
            clock,
            FakePropertyPreferencesStore(
                PropertyPreferences(
                    emptySet(),
                    custom = listOf(
                        CustomProperty(
                            "assignee",
                            PropertyType.TEXT,
                            "Juan"
                        ),
                        CustomProperty("budget", PropertyType.NUMBER, ""),
                        CustomProperty("review", PropertyType.DATE, ""),
                        CustomProperty("owner", PropertyType.TEXT)
                    )
                )
            )
        )

        assertEquals(
            "---\nassignee: Juan\nbudget: 0\nreview: 2026-03-05\n---\n# Ideas\n",
            custom.on("# Ideas\n")
        )
    }
}
