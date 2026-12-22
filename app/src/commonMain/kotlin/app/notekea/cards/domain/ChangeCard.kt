package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore

/**
 * Changes [card] in its note: [change] gets the note's text and the card found in it again (by question and answer
 * when the note changed since it was read), and gives the new text and the card as it is then. Null when the card is
 * gone from its note or the note could not be read or written.
 */
internal suspend fun changeCard(
    noteContentStore: NoteContentStore,
    vaultPath: String,
    card: StudyCard,
    change: (text: String, found: StudyCard) -> Pair<String, StudyCard?>
): AnsweredCard? {
    val text = noteContentStore.read(vaultPath, card.note) ?: return null
    val found = CardFormat.located(text, card) ?: return null
    val (content, changed) = change(text, found)
    if (noteContentStore.write(vaultPath, card.note, content) is Outcome.Failure) return null
    return changed?.let { AnsweredCard(it, text) }
}
