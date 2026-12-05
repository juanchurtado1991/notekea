package app.notekea.editor.domain

/**
 * The study card written by hand in a note: what adding one puts at the end of the note's [text], in the cards'
 * format (the app gives it, from the cards feature).
 */
fun interface HandCards {
    fun added(text: String, question: String, answer: String): String
}
