package app.notekea.feature.editor.domain.blocks

fun interface HandCards {
    fun added(text: String, question: String, answer: String): String
}
