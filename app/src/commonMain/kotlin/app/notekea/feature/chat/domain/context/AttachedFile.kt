package app.notekea.feature.chat.domain.context

data class AttachedFile(
    val name: String,
    val text: String,
    val words: Int,
    val isCut: Boolean
) {
    companion object {
        const val MOST_CHARS = 16_000

        private val WORD = Regex("[\\p{L}\\p{N}]+")

        fun of(name: String, read: String): AttachedFile {
            val text = read.trim()

            return AttachedFile(
                name,
                text.take(MOST_CHARS),
                WORD.findAll(text).count(),
                text.length > MOST_CHARS
            )
        }
    }
}
