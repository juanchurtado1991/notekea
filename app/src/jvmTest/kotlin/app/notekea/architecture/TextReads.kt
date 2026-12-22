package app.notekea.architecture

/** The calls of kotlin.text that read a text by another, as [GrammarCopies] judges what they are given. */
internal object TextReads {
    /**
     * kotlin.text's API that reads a text by another (String, CharSequence and Char, from the stdlib's Strings,
     * StringsJVM and Regex sources), each argument judged; [READ_FIRST]'s judge their first only.
     */
    val READ = setOf(
        "startsWith",
        "endsWith",
        "removePrefix",
        "removeSuffix",
        "removeSurrounding",
        "indexOf",
        "lastIndexOf",
        "indexOfAny",
        "lastIndexOfAny",
        "contains",
        "split",
        "splitToSequence",
        "trim",
        "trimStart",
        "trimEnd",
        "matchEntire",
        "matchAt",
        "find",
        "findAll",
        "containsMatchIn",
        "regionMatches",
        "equals",
        "contentEquals",
        "compareTo",
        "commonPrefixWith",
        "commonSuffixWith",
        "containsAll"
    )

    /** Read by their first argument: what is looked for; the second is what is written or returned instead. */
    val READ_FIRST = setOf(
        "substringBefore",
        "substringAfter",
        "substringBeforeLast",
        "substringAfterLast",
        "replace",
        "replaceFirst",
        "replaceBefore",
        "replaceAfter",
        "replaceBeforeLast",
        "replaceAfterLast"
    )

    // The calls whose receiver, a collection, holds what is looked for: `listOf("---").contains(line)`.
    val IN_COLLECTION = setOf("contains", "indexOf", "lastIndexOf", "containsAll")
    val CONVERTERS = setOf("toRegex", "toPattern")

    // The reads that take a text from its start or whole: a list's marker or a pipe there opens a line.
    val ANCHORING = setOf(
        "matches",
        "matchEntire",
        "matchAt",
        "matchesAt",
        "startsWith",
        "removePrefix",
        "trimStart",
        "regionMatches",
        "commonPrefixWith",
        "equals",
        "contentEquals",
        "removeSurrounding"
    )

    /** Every call [READ] or [READ_FIRST] names. */
    val ALL = READ + READ_FIRST

    val TRIMS = setOf("trimStart")
    val ALL_TRIMS = setOf("trim", "trimStart", "trimEnd")

    /** What reads a text's first character, by the call's name and its arguments: `[0]` is "[" and "0". */
    val FIRST_READS = mapOf(
        "first" to "",
        "firstOrNull" to "",
        "[" to "0",
        "get" to "0",
        "getOrNull" to "0",
        "elementAt" to "0",
        "elementAtOrNull" to "0",
        "take" to "1",
        "substring" to "0,1",
        "subSequence" to "0,1"
    )

    const val LIST_MARKERS = "-*+"
    private const val STAR = "*"
    private val BLANKS = setOf(" ", "\t")

    /**
     * Whether [chars] looked for at a line's start are a list's markers: `*` and another, or one and a blank when
     * [isBlankRead]; `+` and `-` alone are a number's sign (`t.trimStart('+', '-').toIntOrNull()`).
     */
    fun isMarkerSet(chars: List<String>, isBlankRead: Boolean): Boolean {
        val markers = chars
            .filter {
                it in LIST_MARKERS
            }.distinct()

        val isStarSet = markers.size >= 2 && STAR in markers
        val isBlank = isBlankRead && chars.any { it in BLANKS }
        return isStarSet || (markers.isNotEmpty() && isBlank)
    }

    private val ADDRESS_NAMES = listOf("url", "uri", "href", "address")

    /** Whether [name] names a web address (`url`, `pageUrl`, `href`), whose `#` is its fragment's. */
    fun isAddressName(name: String): Boolean = ADDRESS_NAMES.any {
        name.contains(it, true)
    }
}
