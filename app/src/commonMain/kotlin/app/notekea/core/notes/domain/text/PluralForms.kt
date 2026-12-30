package app.notekea.core.notes.domain.text

object PluralForms {
    fun of(word: String, shortest: Int): List<String> = listOfNotNull(
        word,
        word.removeSuffix(suffix = "s").takeIf { it.length >= shortest },
        word.removeSuffix(suffix = "es").takeIf { it.length >= shortest }
    ).distinct()
}
