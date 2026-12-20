package app.notekea.core.notes.domain

import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.preferences.domain.FakePropertyPreferencesStore
import app.notekea.core.preferences.domain.PropertyPreferences
import kotlin.time.Instant

/** [CreateNoteUseCase] over the fakes, for tests of what calls it: new notes start empty, with no property chosen. */
object CreateNotes {
    fun withoutProperties(
        operations: NoteFileOperations,
        store: NoteContentStore = FakeNoteContentStore()
    ) = CreateNoteUseCase(
        noteFileOperations = operations,
        noteContentStore = store,
        defaults = NewNoteDefaults(
            localCalendar = FakeLocalCalendar(),
            clock = FakeClock(currentTime = Instant.fromEpochMilliseconds(epochMilliseconds = 0)),
            preferences = FakePropertyPreferencesStore(
                preferences = PropertyPreferences(newNote = emptySet())
            )
        )
    )
}
