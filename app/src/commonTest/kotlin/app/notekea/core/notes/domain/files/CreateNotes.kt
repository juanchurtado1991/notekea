package app.notekea.core.notes.domain.files

import app.notekea.core.common.FakeClock
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.notes.domain.properties.FakePropertyPreferencesStore
import app.notekea.core.notes.domain.properties.NewNoteDefaults
import app.notekea.core.notes.domain.properties.PropertyPreferences
import kotlin.time.Instant

object CreateNotes {
    fun withoutProperties(
        operations: NoteFileOperations,
        store: NoteContentStore = FakeNoteContentStore()
    ) = CreateNoteUseCase(
        operations,
        store,
        NewNoteDefaults(
            FakeLocalCalendar(),
            FakeClock(Instant.fromEpochMilliseconds(0)),
            FakePropertyPreferencesStore(PropertyPreferences(emptySet()))
        )
    )
}
