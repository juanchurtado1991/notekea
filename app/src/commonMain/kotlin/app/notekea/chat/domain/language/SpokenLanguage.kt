package app.notekea.chat.domain.language

import app.notekea.chat.domain.ChatExchange
import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * The language a person wrote in, named for the model ("Spanish"), so every reply is in it however the notes or the
 * plan's rewording of the request are written; null when a message is too short or mixed to tell.
 */
object SpokenLanguage {
    private const val ENGLISH = "English"
    private const val SPANISH = "Spanish"
    private const val FRENCH = "French"
    private const val PORTUGUESE = "Portuguese"
    private const val GERMAN = "German"
    private const val ITALIAN = "Italian"

    private val WORD = Regex("[\\p{L}']+")

    // A word several languages share counts for each of them: only what one says and the others do not tells it.
    // An exception to the rule against word lists: without them the model has to name the language in every request it
    // reads, which changes the prompt of every turn.
    private val COMMON = mapOf(
        ENGLISH to setOf(
            "the",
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
            "many",
            "today",
            "yesterday",
            "from",
            "but",
            "at",
            "on",
            "not",
            "no",
            "all",
            "were",
            "so"
        ),
        SPANISH to setOf(
            "que",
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
            "cuanto",
            "cuantos",
            "como",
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
            "sobre",
            "tengo",
            "en",
            "más",
            "mas",
            "crea",
            "abre",
            "cambia",
            "pon",
            "o",
            "le",
            "cosa",
            "terminé",
            "haz",
            "hoy",
            "ayer",
            "ahora",
            "donde",
            "cuando",
            "desde",
            "hasta",
            "sin",
            "pero",
            "muy",
            "todo",
            "al",
            "su",
            "sus",
            "esto",
            "eso",
            "son",
            "no"
        ),
        FRENCH to setOf(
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
            "notes",
            "de",
            "la",
            "un",
            "en",
            "y",
            "se",
            "me",
            "note",
            "terminé",
            "hier",
            "quand",
            "où",
            "mais",
            "sans",
            "très",
            "aussi",
            "du",
            "au",
            "aux",
            "il",
            "elle",
            "son",
            "sont",
            "quel",
            "quelle",
            "quelles",
            "quels",
            "combien",
            "ne",
            "pas"
        ),
        PORTUGUESE to setOf(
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
            "quais",
            "qual",
            "escrevi",
            "notas",
            "em",
            "com",
            "para",
            "que",
            "de",
            "por",
            "se",
            "me",
            "este",
            "esta",
            "está",
            "como",
            "mas",
            "nota",
            "abre",
            "hoje",
            "ontem",
            "agora",
            "quando",
            "onde",
            "desde",
            "até",
            "sem",
            "muito",
            "todo",
            "ao",
            "seu",
            "isto",
            "isso",
            "são"
        ),
        GERMAN to setOf(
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
            "in",
            "des",
            "es",
            "da",
            "um",
            "heute",
            "gestern",
            "wann",
            "wo",
            "aber",
            "ohne",
            "auch",
            "den",
            "dem",
            "von",
            "zu",
            "auf",
            "sind",
            "welche",
            "kein"
        ),
        ITALIAN to setOf(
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
            "note",
            "ho",
            "scritto",
            "la",
            "un",
            "mi",
            "i",
            "in",
            "o",
            "del",
            "da",
            "se",
            "me",
            "ma",
            "qui",
            "nota",
            "oggi",
            "ieri",
            "quando",
            "dove",
            "senza",
            "anche",
            "di",
            "al",
            "dei",
            "delle",
            "suo",
            "questo",
            "quali",
            "quanto",
            "no",
            "non"
        )
    )

    // Words only one language says, each worth two: enough alone ("gracias!", "merci").
    private val OWN = mapOf(
        ENGLISH to setOf(
            "thanks",
            "hello"
        ),
        SPANISH to setOf(
            "qué",
            "cuál",
            "cuáles",
            "cuánto",
            "cuántos",
            "cómo",
            "dónde",
            "quién",
            "escribí",
            "hola",
            "gracias",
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
            "mueve"
        ),
        FRENCH to setOf(
            "bonjour",
            "merci"
        ),
        PORTUGUESE to setOf(
            "obrigado",
            "obrigada",
            "olá"
        ),
        GERMAN to setOf(
            "danke",
            "hallo"
        ),
        ITALIAN to setOf(
            "ciao",
            "grazie"
        )
    )

    // Letters several of the languages write, each worth a common word, and then those of one alone.
    private val LETTERS = mapOf(
        SPANISH to Regex("[áíóú]"),
        FRENCH to Regex("[çàèêôù]"),
        PORTUGUESE to Regex("[áíóúçàêô]"),
        ITALIAN to Regex("[àèìòù]")
    )

    private val MARKS = mapOf(
        SPANISH to Regex("[¿¡ñ]"),
        FRENCH to Regex("[œëîïû]"),
        PORTUGUESE to Regex("[ãõ]"),
        GERMAN to Regex("[äöüß]")
    )

    // A language asked for by name ("in Spanish please", "en inglés") wins over the one the message is written in.
    private val ASKED = mapOf(
        SPANISH to listOf("spanish", "español", "espanol", "castellano", "espagnol", "spanisch"),
        ENGLISH to listOf("english", "inglés", "ingles", "anglais", "englisch"),
        FRENCH to listOf("french", "francés", "frances", "français", "francais", "französisch"),
        PORTUGUESE to listOf("portuguese", "portugués", "portugues", "português", "portugais"),
        GERMAN to listOf("german", "alemán", "aleman", "deutsch", "allemand"),
        ITALIAN to listOf("italian", "italiano", "italien")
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
        // The letters of an address ("com", "docs") are words of no language.
        val lower = text.replace(MarkdownPatterns.WEB_ADDRESS, " ").lowercase()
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
            val letters = LETTERS[language]?.findAll(input = text)?.count() ?: 0
            val marks = MARKS[language]?.findAll(input = text)?.count() ?: 0

            val own = OWN[language].orEmpty()

            words.count {
                it in common
            } + words.count {
                it in own
            } * OWN_WEIGHT + letters + marks * MARK_WEIGHT
        }

        val best = scores.maxBy { it.value }
        val isTied = scores.count { it.value == best.value } > 1

        // A text the languages tie on is the first of them when it is mostly their words ("notas de Ana"); when they
        // are few among others, it is of a language not known here.
        val isMostlyTold = best.value * 2 >= words.size
        val isClear = best.value >= MIN_SCORE && (!isTied || isMostlyTold)

        return best.key.takeIf { isClear }
    }

    private val CLAUSE_END = Regex("[.!?¿¡:;\\n]")
    private const val QUESTION = "?"
    private const val OPENING_QUESTION = "¿"
    private const val MARK_WEIGHT = 2
    private const val OWN_WEIGHT = 2
    private const val MIN_SCORE = 2
}
