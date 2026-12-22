package app.notekea.editor.domain

/** Adds a hand-written study card at the end of a note's [text], in the cards' format. */
fun interface HandCards {
    fun added(text: String, question: String, answer: String): String
}
