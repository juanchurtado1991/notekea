package app.notekea.editor.presentation.viewmodel

import app.notekea.core.notes.domain.CardLine
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.editor.domain.HandCards
import app.notekea.editor.domain.NoteCard
import app.notekea.editor.presentation.model.CardDraft
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent

/**
 * A study card written by hand (More › Study card): its dialog opens with the selection as its answer, and the card
 * goes at the note's end as one edit, under the cards' heading the note gets once. A card of the note is edited in
 * the same dialog.
 */
internal class EditorCards(
    private val host: EditorHost,
    private val textEdits: EditorTextEdits,
    private val handCards: HandCards
) {
    fun on(intent: EditorIntent.Card) {
        when (intent) {
            EditorIntent.OnCardOpen -> {
                open()
            }

            is EditorIntent.OnCardEdit -> {
                edit(range = intent.range)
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
        val selected = textEdits.selectedText()
        // The note's own cards, selected, are no answer.
        val isDeck = NoteCard.of(text = selected, start = 0, isDeck = true) != null
        val answer = if (isDeck) "" else selected.trim()
        host.reduce { it.copy(cardDraft = CardDraft(answer = answer)) }
    }

    private fun edit(range: IntRange) {
        if (!host.state.value.isEditable) return
        val written = textEdits.textAt(range = range) ?: return
        val card = CardLine.of(line = written) ?: return
        val draft = CardDraft(card.answer, card.question, range = range, written = written)
        host.reduce { it.copy(cardDraft = draft) }
    }

    /** Writes the card of [draft] again, unless its line is no longer the one the dialog opened with. */
    private fun rewrite(draft: CardDraft, question: String, answer: String) {
        val range = draft.range ?: return

        textEdits.replaceIfStill(
            range = range,
            written = draft.written,
            replacement = CardLine.rewritten(
                line = draft.written,
                question = question,
                answer = answer
            )
        )
    }

    private fun add(question: String, answer: String) {
        val state = host.state.value
        // A note that can no longer be edited (deleted, or changed on disk) takes no card: the dialog closes.
        if (!state.isEditable) return host.reduce { it.copy(cardDraft = null) }
        val isWritten = question.isNotBlank() && answer.isNotBlank()
        if (!isWritten) return
        val edited = state.cardDraft?.takeUnless { it.isNew }

        if (edited != null) {
            rewrite(draft = edited, question = question, answer = answer)
            host.reduce { it.copy(cardDraft = null) }
            return host.emit(effect = EditorEffect.FocusText)
        }

        // The note's properties too: a deck tagged there gets no second heading.
        val text =
            FrontmatterBlocks.headerOf(properties = state.propertiesSource) + host.buffer.text

        val added = handCards.added(text = text, question = question, answer = answer)
        host.buffer.edit { replace(start = length, end = length, text = added) }
        host.reduce { it.copy(cardDraft = null) }
        host.emit(effect = EditorEffect.FocusText)
    }
}
