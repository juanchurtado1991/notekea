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
        val isWritten = question.isNotBlank() && answer.isNotBlank()
        val isAdded = host.state.value.isEditable && isWritten
        if (!isAdded) return
        val text = host.buffer.text.toString()
        val added = handCards.added(text = text, question = question, answer = answer)
        host.buffer.edit { replace(start = length, end = length, text = added) }
        host.reduce { it.copy(cardDraft = null) }
        host.emit(effect = EditorEffect.FocusText)
    }
}
