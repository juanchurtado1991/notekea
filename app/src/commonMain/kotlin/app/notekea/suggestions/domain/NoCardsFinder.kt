package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.StudyDeck

/**
 * Notes with no study cards in a folder the person studies: where at least [LEAST_DECKS] notes, and half of them,
 * have cards, a note long enough to study that has none. One suggestion a note; a daily note is left out.
 */
internal class NoCardsFinder {
    fun of(look: VaultLook): List<Suggestion.NoCards> = look
        .byFolder
        .flatMap { (folder, inFolder) ->
            val notes = inFolder.filter { look.dayOf(it.file.path) == null }
            val decks = notes.count { StudyDeck.isDeck(it) }
            val isStudied = decks >= LEAST_DECKS && decks * 2 >= notes.size
            if (!isStudied) return@flatMap emptyList()

            notes
                .filterNot { StudyDeck.isDeck(it) }
                .filter {
                    (look.texts[it.file.path]?.folded?.length ?: 0) >= LEAST_CHARACTERS
                }.map { Suggestion.NoCards(it.file.path, folder) }
        }

    private companion object {
        const val LEAST_DECKS = 2
        const val LEAST_CHARACTERS = 300
    }
}
