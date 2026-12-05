package app.notekea.editor.presentation.viewmodel

import app.notekea.editor.domain.HandCards
import app.notekea.editor.presentation.model.CardDraft
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent

/**
 * A study card written by hand (More › Study card): its dialog opens with the selection as its answer, and the card
 * goes at the note's end as one edit, under the cards' heading the note gets once.
 */
internal class EditorCards(
    private val host: EditorHost,
    private val handCards: HandCards
) {
    fun on(intent: EditorIntent.Card) {
        when (intent) {
            EditorIntent.OnCardOpen -> {
                open()
            }

            EditorIntent.OnCardClose -> {
                host.reduce { it.copy(cardDraft = null) }
            }

            is EditorIntent.OnCardAdd -> {
                add(question = intent.question, answer = intent.answer)
            }
        }
    }

    private fun open() {
        if (!host.state.value.isEditable) return
        val selection = host.buffer.selection

        val selected = host
            .buffer
            .text
            .substring(startIndex = selection.min, endIndex = selection.max)

        host.reduce { it.copy(cardDraft = CardDraft(answer = selected.trim())) }
    }

    private fun add(question: String, answer: String) {
        val state = host.state.value
        // A note that can no longer be edited (deleted, or changed on disk) takes no card: the dialog closes.
        if (!state.isEditable) return host.reduce { it.copy(cardDraft = null) }
        val isWritten = question.isNotBlank() && answer.isNotBlank()
        if (!isWritten) return
        // The note's properties too: a deck tagged there gets no second heading.
        val text = state.propertiesSource + "\n" + host.buffer.text
        val added = handCards.added(text = text, question = question, answer = answer)
        host.buffer.edit { replace(start = length, end = length, text = added) }
        host.reduce { it.copy(cardDraft = null) }
        host.emit(effect = EditorEffect.FocusText)
    }
}
