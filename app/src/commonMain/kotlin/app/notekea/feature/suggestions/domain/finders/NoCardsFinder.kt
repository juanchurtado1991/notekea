package app.notekea.feature.suggestions.domain.finders

import app.notekea.core.notes.domain.cards.StudyDeck
import app.notekea.feature.suggestions.domain.Suggestion
import app.notekea.feature.suggestions.domain.VaultLook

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
