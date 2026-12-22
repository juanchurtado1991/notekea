package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import kotlin.time.Clock
import kotlin.time.Instant

/** What the chat's requests are worked on with: today, what changed in the vault and what it holds. */
internal class ChatContext(
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val host: ChatHost
) {
    /** Today's date as the model reads it, YYYY-MM-DD. */
    fun today(): String = day().iso

    /** Today for the talk, with what changed in [notes]: "2026-11-11. Notes changed today: none. Last changed: …". */
    fun todayIn(notes: Collection<NoteEntry>): String {
        val (latest, changedToday) = changesIn(notes)
        val changed = changedToday.joinToString().ifEmpty { NONE }

        val last = latest
            ?.let { (path, at) ->
                " The last changed note is ${path.bare()}, changed on ${localCalendar.momentOf(at).date.iso}."
            }.orEmpty()

        return "${today()}. Notes changed today: $changed.$last"
    }

    /** The note changed last in [notes], with when, and those changed today, by their paths without the extension. */
    private fun changesIn(notes: Collection<NoteEntry>): Pair<Pair<RelativePath, Instant>?, List<String>> {
        val latest = notes
            .mapNotNull { note ->
                note.file.modifiedAt?.let { note.file.path to it }
            }.maxByOrNull { it.second }

        val day = day()

        val changedToday = notes
            .filter { note ->
                note.file.modifiedAt?.let {
                    localCalendar.momentOf(instant = it).date == day
                } == true
            }.map { it.file.path.bare() }

        return latest to changedToday
    }

    /** What the loop may name: the [looked] notes, the closest to [request] first, and every folder and tag. */
    fun contextOf(
        request: String,
        notes: Collection<NoteEntry>,
        looked: Collection<NoteEntry>,
        openNote: RelativePath?
    ): ActionContext {
        val words = TextFolder.words(request, SHORTEST_WORD).toSet()

        val paths = notes.map { it.file.path }

        val names = looked
            .map { it.file.path }
            .sortedByDescending { path ->
                val folded = TextFolder.fold(path.value)
                words.count { it in folded }
            }.map { it.bare() }

        val (latest, changedToday) = changesIn(notes)

        return ActionContext(
            today(),
            working = host.working?.described(),
            changedToday = changedToday,
            openNote = openNote?.bare(),
            latestNote = latest?.first?.bare(),
            folders = ActionContext.foldersOf(paths),
            notes = names,
            properties = notes
                .flatMap { note ->
                    note.metadata.properties.map { it.key }
                }.distinct()
                .sorted(),
            tags = notes
                .flatMap { it.allTags }
                .distinct()
                .sorted(),
            themes = ColorTheme.entries.map { it.name.lowercase() } + MODE_THEMES
        )
    }

    private fun day(): CalendarDate = CalendarDate.today(localCalendar, clock)

    private companion object {
        const val NONE = "none"
        const val SHORTEST_WORD = 3

        // The app's light or dark mode, which set_theme also takes.
        val MODE_THEMES = listOf("dark", "light", "system")
    }
}
