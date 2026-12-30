package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore

/** Finds the card again in the note's current text; null when it is gone or the note could not be read or written. */
internal suspend fun changeCard(
    noteContentStore: NoteContentStore,
    vaultPath: String,
    card: StudyCard,
    change: (text: String, found: StudyCard) -> Pair<String, StudyCard?>
): StudyCard? {
    val text = noteContentStore.read(vaultPath, card.note) ?: return null
    val found = CardFormat.located(text, card) ?: return null
    val (content, changed) = change(text, found)
    val written = noteContentStore.replace(vaultPath, card.note, text, content)
    if (written is Outcome.Failure) return null
    return changed
}
