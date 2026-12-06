package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.StudyDeck
import app.notekea.core.notes.domain.templates.DailyNotes

/**
 * Notes with no study cards in a folder the person studies: where at least [LEAST_DECKS] notes, and half of them,
 * have cards, a note long enough to study that has none. One suggestion a note; a daily note is left out.
 */
internal class NoCardsFinder {
    private val dailyNotes = DailyNotes()

    fun of(look: VaultLook): List<Suggestion.NoCards> = look
        .written
        .filter {
            dailyNotes.dateOf(path = it.file.path, settings = look.daily) == null
        }
        .mapNotNull { note ->
            note
                .file
                .path
                .parent
                ?.takeUnless { it.isRoot }
                ?.let {
                    it to note
                }
        }
        .groupBy(
            keySelector = { it.first },
            valueTransform = { it.second }
        )
        .flatMap { (folder, notes) ->
            val decks = notes.count { StudyDeck.isDeck(note = it) }
            val isStudied = decks >= LEAST_DECKS && decks * 2 >= notes.size
            if (!isStudied) return@flatMap emptyList()

            notes
                .filterNot { StudyDeck.isDeck(note = it) }
                .filter {
                    (look.texts[it.file.path]?.folded?.length ?: 0) >= LEAST_CHARACTERS
                }
                .map { Suggestion.NoCards(path = it.file.path, folder = folder) }
        }

    private companion object {
        const val LEAST_DECKS = 2
        const val LEAST_CHARACTERS = 300
    }
}
