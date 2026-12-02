package app.notekea.cards.domain

/**
 * A card the model proposes from a note: [question], [answer] and the note's [sentence] it comes from; the maker also
 * says its [subject] and whether it is worth knowing for long ([isLasting]), which a card written anew has not.
 */
data class ProposedCard(
    val question: String,
    val answer: String,
    val sentence: String,
    val subject: String = "",
    val isLasting: Boolean = true
)
