package app.notekea.chat.domain.sources

import app.notekea.core.notes.domain.TextFolder

/**
 * The country a web search is made in (`docs/agent-web.md`, "The region"): by its name in English or Spanish, as a
 * request ("in Mexico", "en Colombia") or the memory ("I live in Bogotá, Colombia") says it, to its ISO code.
 */
object Countries {
    /** The ISO code of the country of the first place [text] names; null when it names none. */
    fun codeIn(text: String): String? {
        val words = TextFolder.fold(text = text)

        val places = NAMED
            .findAll(input = words)
            .filter { isPlace(named = it, words = words, text = text) }
            .toList()

        // "Armenia, Quindío, Colombia": a place is written from the small to the large, its parts joined by commas,
        // so of the names of one place the last is its country.
        val country = places
            .zipWithNext()
            .takeWhile { (place, next) ->
                val between = words.substring(
                    startIndex = place.range.last + 1,
                    endIndex = next.range.first
                )

                SAME_PLACE.matches(input = between)
            }
            .lastOrNull()
            ?.second

        val named = country ?: places.firstOrNull() ?: return null
        return CODES[named.value]
    }

    // A name that is also a word or a person's ("chile relleno", "usa la web", "ask Jordan") is a country only where
    // a place is said: after "in" or "en" ("in the USA", "en Chile"), or as the part of an address said so, after a
    // comma and with its capital ("in Valparaíso, Chile"). Not after "a" or "to": "a turkey", "write to Jordan"; not
    // in a list of people (the code review of 2026-12-03: "Thanks, Jordan", "invite Ana, Chad").
    private fun isPlace(named: MatchResult, words: String, text: String): Boolean {
        if (named.value !in CountryNames.ALSO_WORDS) return true
        val start = named.range.first
        val before = words.substring(startIndex = 0, endIndex = start)
        val isAddressed = ADDRESSED.containsMatchIn(input = before) && text[start].isUpperCase()
        return isAddressed || SAID_IN.containsMatchIn(input = before)
    }

    /** The name of the country of [code] as a search writes it ("Costa Rica"); null for a code it does not know. */
    fun nameOf(code: String): String? = CountryNames
        .BY_CODE[code.uppercase()]
        ?.first()
        ?.split(" ")
        ?.joinToString(separator = " ") { word ->
            word.replaceFirstChar { it.uppercase() }
        }

    private val CODES: Map<String, String> = CountryNames
        .BY_CODE
        .flatMap { (code, names) ->
            names.map {
                it to code
            }
        }
        .toMap()

    // Any of the names as a whole word, the longest first: "guinea ecuatorial" is not "guinea". A new place is
    // another one: "New Mexico", "Nuevo México" (the code review of 2026-12-03: New Mexico was searched as Mexico).
    private val NAMED = Regex(
        pattern = CODES
            .keys
            .sortedByDescending { it.length }
            .joinToString(
                separator = "|",
                prefix = "(?<![a-z])(?<!new )(?<!nuevo )(?<!nueva )(?:",
                postfix = ")(?![a-z])"
            ) { Regex.escape(literal = it) }
    )

    private val SAID_IN = Regex(pattern = "(?<![a-z])(?:en|in|desde|from) (?:(?:the|el|la) )?$")

    // An address said where one lives, ended by a comma: "in Amman, ", "near Webster City, Hamilton County, ".
    private val ADDRESSED = Regex(
        pattern = "(?<![a-z])(?:en|in|near|cerca de) [^,.;:!?()]{1,40}(?:\\([^)]*\\))?(?:, [^,.;:!?()]{1,30})*, $"
    )

    // What lies between two names of one place: nothing but a comma, or the parts between them ("…, Quindío, …").
    private val SAME_PLACE = Regex(pattern = "(?:, [^,.;:!?()]{1,30})*, ")
}
