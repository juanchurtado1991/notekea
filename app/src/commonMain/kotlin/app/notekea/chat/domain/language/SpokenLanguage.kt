package app.notekea.chat.domain.language

import app.notekea.chat.domain.ChatExchange

/**
 * The language a person wrote in, named for the model ("Spanish"), so every reply is in it however the notes or the
 * plan's rewording of the request are written; null when a message is too short or mixed to tell.
 */
object SpokenLanguage {
    private val WORD = Regex("[\\p{L}']+")

    private val COMMON = mapOf(
        "English" to setOf(
            "the",
            "thanks",
            "hello",
            "what",
            "my",
            "is",
            "are",
            "of",
            "and",
            "to",
            "in",
            "how",
            "when",
            "where",
            "who",
            "which",
            "do",
            "does",
            "did",
            "i",
            "you",
            "can",
            "this",
            "that",
            "with",
            "for",
            "please",
            "about",
            "notes",
            "note",
            "tell",
            "me",
            "show",
            "write",
            "make",
            "add",
            "it",
            "was",
            "have",
            "much",
            "many"
        ),
        "Spanish" to setOf(
            "que",
            "qué",
            "de",
            "la",
            "el",
            "los",
            "las",
            "mis",
            "mi",
            "una",
            "un",
            "por",
            "para",
            "con",
            "hay",
            "es",
            "esta",
            "está",
            "este",
            "notas",
            "nota",
            "tareas",
            "cuál",
            "cuáles",
            "cuanto",
            "cuánto",
            "cuántos",
            "cuantos",
            "cómo",
            "como",
            "dónde",
            "quién",
            "quien",
            "y",
            "del",
            "lo",
            "se",
            "me",
            "podés",
            "puedes",
            "decime",
            "dime",
            "escribe",
            "escribí",
            "hola",
            "gracias",
            "sobre",
            "tengo",
            "en",
            "más",
            "mas",
            "terminé",
            "cambié",
            "leí",
            "libros",
            "recetas",
            "reuniones",
            "proyectos",
            "necesito",
            "quiero",
            "crea",
            "créame",
            "borra",
            "añade",
            "agrega",
            "abre",
            "muestra",
            "cuándo",
            "mueve",
            "cambia",
            "pon"
        ),
        "French" to setOf(
            "le",
            "les",
            "des",
            "est",
            "je",
            "j'ai",
            "que",
            "qui",
            "quoi",
            "sur",
            "mes",
            "mon",
            "ma",
            "une",
            "et",
            "dans",
            "pour",
            "avec",
            "voudrais",
            "savoir",
            "écrit",
            "ce",
            "c'est",
            "bonjour",
            "merci",
            "notes"
        ),
        "Portuguese" to setOf(
            "o",
            "os",
            "as",
            "da",
            "do",
            "das",
            "dos",
            "um",
            "uma",
            "é",
            "você",
            "não",
            "meu",
            "minha",
            "sobre",
            "obrigado",
            "obrigada",
            "olá",
            "quais",
            "qual",
            "escrevi",
            "notas",
            "em",
            "com",
            "para"
        ),
        "German" to setOf(
            "der",
            "die",
            "das",
            "ist",
            "und",
            "ich",
            "was",
            "wie",
            "mein",
            "meine",
            "über",
            "nicht",
            "mit",
            "für",
            "ein",
            "eine",
            "habe",
            "notizen",
            "danke",
            "hallo"
        ),
        "Italian" to setOf(
            "il",
            "lo",
            "gli",
            "della",
            "che",
            "è",
            "sono",
            "mio",
            "mia",
            "miei",
            "le",
            "una",
            "per",
            "con",
            "cosa",
            "ciao",
            "grazie",
            "note",
            "ho",
            "scritto"
        )
    )

    // A word only one language says, enough alone: "gracias!", "merci".
    private val OWN = setOf(
        "cuántos",
        "cuántas",
        "cuánto",
        "cuánta",
        "qué",
        "cuál",
        "cuáles",
        "dónde",
        "quién",
        "cómo",
        "terminé",
        "escribí",
        "cambié",
        "leí",
        "libros",
        "recetas",
        "reuniones",
        "proyectos",
        "necesito",
        "quiero",
        "créame",
        "borra",
        "añade",
        "agrega",
        "muestra",
        "cuándo",
        "mueve",
        "gracias",
        "hola",
        "thanks",
        "hello",
        "merci",
        "bonjour",
        "obrigado",
        "obrigada",
        "olá",
        "danke",
        "hallo",
        "grazie",
        "ciao"
    )

    private val MARKS = mapOf(
        "Spanish" to Regex("[¿¡ñ]"),
        "French" to Regex("[çœàèêëîïôûù]"),
        "Portuguese" to Regex("[ãõ]"),
        "German" to Regex("[äöüß]")
    )

    // A language asked for by name ("in Spanish please", "en inglés") wins over the one the message is written in.
    private val ASKED = mapOf(
        "Spanish" to listOf("spanish", "español", "espanol", "castellano", "espagnol", "spanisch"),
        "English" to listOf("english", "inglés", "ingles", "anglais", "englisch"),
        "French" to listOf("french", "francés", "frances", "français", "francais", "französisch"),
        "Portuguese" to listOf("portuguese", "portugués", "portugues", "português", "portugais"),
        "German" to listOf("german", "alemán", "aleman", "deutsch", "allemand"),
        "Italian" to listOf("italian", "italiano", "italien")
    )
    private val ASKING = Regex("\\b(in|en|em|auf|na)\\s+(\\p{L}+)")

    /**
     * The language of [text], or when it is too short to tell ("gracias!"), the one of the latest question of
     * [history] that tells, so a Spanish chat thanked is answered in Spanish.
     */
    fun inChat(text: String, history: List<ChatExchange>): String? = of(text) ?: history
        .asReversed()
        .firstNotNullOfOrNull { of(it.question) }

    fun of(text: String): String? {
        val lower = text.lowercase()
        return askedIn(lower) ?: writtenIn(lower)
    }

    // The language a clause asks the reply in ("in Spanish please", "Answer in Spanish: …"). A question that tells
    // its own language asks about the one it names: "which of my notes are in Spanish?" is answered in English.
    private fun askedIn(text: String): String? = ASKING
        .findAll(input = text)
        .firstNotNullOfOrNull { match ->
            val language = ASKED
                .entries
                .firstOrNull {
                    match.groupValues[2] in it.value
                }?.key

            val start = CLAUSE_END
                .findAll(input = text)
                .lastOrNull { it.range.first < match.range.first }

            val end = CLAUSE_END.find(
                text,
                match.range.last + 1
            )

            val isQuestion = start?.value == OPENING_QUESTION || end?.value == QUESTION

            // The clause's own words, without the language it names.
            val rest = text
                .substring(
                    startIndex = start?.range?.last?.plus(1) ?: 0,
                    endIndex = end?.range?.first ?: text.length
                ).replace(match.value, " ")

            val isAbout = isQuestion && writtenIn(text = rest) != null
            language?.takeUnless { isAbout }
        }

    private fun writtenIn(text: String): String? {
        val words = WORD
            .findAll(input = text)
            .map { it.value }
            .toList()

        val scores = COMMON.mapValues { (language, common) ->
            val marks = MARKS[language]?.findAll(input = text)?.count() ?: 0

            words.count {
                it in common
            } + words.count {
                it in OWN && it in common
            } + marks * MARK_WEIGHT
        }

        val best = scores.maxBy { it.value }
        val isClear = best.value >= MIN_SCORE && scores.count { it.value == best.value } == 1

        return best.key.takeIf { isClear }
    }

    private val CLAUSE_END = Regex("[.!?¿¡:;\\n]")
    private const val QUESTION = "?"
    private const val OPENING_QUESTION = "¿"
    private const val MARK_WEIGHT = 2
    private const val MIN_SCORE = 2
}
