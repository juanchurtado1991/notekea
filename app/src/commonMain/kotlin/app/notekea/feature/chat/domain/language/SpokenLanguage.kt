package app.notekea.feature.chat.domain.language

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.feature.chat.domain.ChatExchange

object SpokenLanguage {
    private const val ENGLISH = "English"
    private const val SPANISH = "Spanish"
    private const val FRENCH = "French"
    private const val PORTUGUESE = "Portuguese"
    private const val GERMAN = "German"
    private const val ITALIAN = "Italian"

    private val WORD = Regex("[\\p{L}']+")

    // A deliberate exception to the no-word-lists rule: asking the model the language would change every turn's prompt.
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
            "many"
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
            "pon"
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
            "en",
            "combien",
            "terminé"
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
            "nota"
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
            "notizen"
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
            "scritto"
        )
    )

    private val OWN = mapOf(
        ENGLISH to setOf("thanks", "hello"),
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
            "terminé",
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
        FRENCH to setOf("bonjour", "merci"),
        PORTUGUESE to setOf(
            "obrigado",
            "obrigada",
            "olá"
        ),
        GERMAN to setOf("danke", "hallo"),
        ITALIAN to setOf("ciao", "grazie")
    )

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

    private val ASKED = mapOf(
        SPANISH to listOf("spanish", "español", "espanol", "castellano", "espagnol", "spanisch"),
        ENGLISH to listOf("english", "inglés", "ingles", "anglais", "englisch"),
        FRENCH to listOf("french", "francés", "frances", "français", "francais", "französisch"),
        PORTUGUESE to listOf("portuguese", "portugués", "portugues", "português", "portugais"),
        GERMAN to listOf("german", "alemán", "aleman", "deutsch", "allemand"),
        ITALIAN to listOf("italian", "italiano", "italien")
    )
    private val ASKING = Regex("\\b(in|en|em|auf|na)\\s+(\\p{L}+)")

    fun inChat(text: String, history: List<ChatExchange>): String? = of(text) ?: history
        .asReversed()
        .firstNotNullOfOrNull { of(it.question) }

    fun of(text: String): String? {
        val lower = text.replace(MarkdownPatterns.WEB_ADDRESS, StringPatterns.SPACE).lowercase()
        return askedIn(lower) ?: writtenIn(lower)
    }

    // A question in its own language that names another is answered in its own: "which notes are in Spanish?".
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

            val end = CLAUSE_END.find(text, match.range.last + 1)

            val isQuestion = start?.value == OPENING_QUESTION || end?.value == QUESTION

            val rest = text
                .substring(
                    startIndex = start?.range?.last?.plus(1) ?: 0,
                    endIndex = end?.range?.first ?: text.length
                ).replace(match.value, StringPatterns.SPACE)

            val isAbout = isQuestion && writtenIn(text = rest) != null
            language?.takeUnless { isAbout }
        }

    // Only shared words: the first language that has them, or none when they are few among the text's.
    private fun writtenIn(text: String): String? {
        val words = WORD
            .findAll(input = text)
            .map { it.value }
            .toList()

        val scores = COMMON
            .mapValues { (language, common) ->
                val letters = LETTERS[language]?.findAll(input = text)?.count() ?: 0
                val marks = marksOf(language, text)

                val own = OWN[language].orEmpty()

                words.count {
                    it in common
                } + words.count {
                    it in own
                } * OWN_WEIGHT + letters + marks * MARK_WEIGHT
            }.filterValues { it >= MIN_SCORE }

        val most = scores.values.maxOrNull() ?: return null

        val told = scores.keys.firstOrNull { language ->
            scores[language] == most && hasOwn(language, words, text)
        }

        return told ?: scores
            .entries
            .first()
            .takeIf { it.value * SHARED_AMONG >= words.size }
            ?.key
    }

    private fun hasOwn(language: String, words: List<String>, text: String): Boolean {
        val others = COMMON.minus(language).values

        val isWordOwn = words.any { word ->
            val isAlone = word in COMMON.getValue(language) && others.none { word in it }
            isAlone || word in OWN[language].orEmpty()
        }

        return isWordOwn || marksOf(language, text) > 0
    }

    private fun marksOf(language: String, text: String): Int = MARKS[language]?.findAll(input = text)?.count() ?: 0

    private val CLAUSE_END = Regex("[.!?¿¡:;\\n]")
    private const val QUESTION = "?"
    private const val OPENING_QUESTION = "¿"
    private const val MARK_WEIGHT = 2
    private const val OWN_WEIGHT = 2
    private const val MIN_SCORE = 2

    private const val SHARED_AMONG = 4
}
