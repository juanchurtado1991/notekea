package app.notekea.editor.domain

fun interface HandCards {
    fun added(text: String, question: String, answer: String): String
}
