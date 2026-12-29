package app.notekea.chat.domain.writing

/** A note's [text] the model wrote, with the figures in it that what it was written from does not hold ([unbacked]). */
internal data class WrittenBody(
    val text: String,
    val unbacked: List<String> = emptyList()
)
