package app.notekea.architecture

internal object TextReads {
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

    val IN_COLLECTION = setOf("contains", "indexOf", "lastIndexOf", "containsAll")
    val CONVERTERS = setOf("toRegex", "toPattern")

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

    val ALL = READ + READ_FIRST

    val TRIMS = setOf("trimStart")
    val ALL_TRIMS = setOf("trim", "trimStart", "trimEnd")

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

    fun isAddressName(name: String): Boolean = ADDRESS_NAMES.any {
        name.contains(it, true)
    }
}
