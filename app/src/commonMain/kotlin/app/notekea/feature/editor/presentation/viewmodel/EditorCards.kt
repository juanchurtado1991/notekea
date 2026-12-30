package app.notekea.feature.editor.presentation.viewmodel

import app.notekea.core.notes.domain.cards.CardLine
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.feature.editor.domain.blocks.HandCards
import app.notekea.feature.editor.domain.blocks.NoteCard
import app.notekea.feature.editor.presentation.model.CardDraft
import app.notekea.feature.editor.presentation.model.EditorEffect
import app.notekea.feature.editor.presentation.model.EditorIntent

internal class EditorCards(
    private val host: EditorHost,
    private val textEdits: EditorTextEdits,
    private val handCards: HandCards
) {
    private var place: KeptPlace? = null

    fun on(intent: EditorIntent.Card) {
        when (intent) {
            EditorIntent.OnCardOpen -> {
                open()
            }

            is EditorIntent.OnCardEdit -> {
                edit(intent.range)
            }

            EditorIntent.OnCardClose -> {
                close()
            }

            is EditorIntent.OnCardAdd -> {
                add(intent.question, intent.answer)
            }
        }
    }

    private fun open() {
        if (!host.state.value.isEditable) return
        val selected = textEdits.selectedText()
        val isDeck = NoteCard.of(text = selected, start = 0, isDeck = true) != null
        val answer = if (isDeck) "" else selected.trim()
        host.reduce { it.copy(cardDraft = CardDraft(answer)) }
    }

    private fun edit(range: IntRange) {
        if (!host.state.value.isEditable) return
        val written = textEdits.textAt(range) ?: return
        val card = CardLine.of(written) ?: return
        val draft = CardDraft(card.answer, card.question, range, written)
        textEdits.release(place)
        place = textEdits.hold(range)
        host.reduce { it.copy(cardDraft = draft) }
    }

    private fun close() {
        textEdits.release(place)
        place = null
        host.reduce { it.copy(cardDraft = null) }
    }

    private fun rewrite(draft: CardDraft, question: String, answer: String) {
        val range = textEdits.rangeOf(place)
            ?: return host.reduce { it.copy(cardDraft = draft.copy(isGone = true)) }

        textEdits.replaceIfStill(
            range,
            draft.written,
            CardLine.rewritten(
                draft.written,
                question,
                answer
            )
        )

        close()
        host.emit(EditorEffect.FocusText)
    }

    private fun add(question: String, answer: String) {
        val state = host.state.value
        if (!state.isEditable) return close()
        val isWritten = question.isNotBlank() && answer.isNotBlank()
        if (!isWritten) return
        val edited = state.cardDraft?.takeUnless { it.isNew }

        if (edited != null) return rewrite(edited, question, answer)

        val text = FrontmatterBlocks.headerOf(properties = state.propertiesSource) + host.buffer.text

        val added = handCards.added(text, question, answer)
        host.buffer.edit { replace(length, length, added) }
        close()
        host.emit(EditorEffect.FocusText)
    }
}
