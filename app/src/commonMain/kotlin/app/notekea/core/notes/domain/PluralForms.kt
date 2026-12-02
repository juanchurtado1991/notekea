package app.notekea.core.notes.domain

/** A word as written and without a plural's ending: "recipes" is also "recipe", "reuniones" also "reunion". */
object PluralForms {
    /** The forms of [word], none shorter than [shortest]. */
    fun of(word: String, shortest: Int): List<String> = listOfNotNull(
        word,
        word.removeSuffix(suffix = "s").takeIf { it.length >= shortest },
        word.removeSuffix(suffix = "es").takeIf { it.length >= shortest }
    ).distinct()
}
