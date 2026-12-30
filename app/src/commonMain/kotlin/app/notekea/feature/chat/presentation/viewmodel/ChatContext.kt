package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.actions.ActionContext
import kotlin.time.Clock
import kotlin.time.Instant

internal class ChatContext(
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val host: ChatHost
) {
    fun today(): String = day().iso

    fun todayIn(notes: Collection<NoteEntry>): String {
        val (latest, changedToday) = changesIn(notes)
        val changed = changedToday.joinToString().ifEmpty { NONE }

        val last = latest
            ?.let { (path, at) ->
                " The last changed note is ${path.bare()}, changed on ${localCalendar.momentOf(at).date.iso}."
            }.orEmpty()

        return "${today()}. Notes changed today: $changed.$last"
    }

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

        val MODE_THEMES = listOf("dark", "light", "system")
    }
}
