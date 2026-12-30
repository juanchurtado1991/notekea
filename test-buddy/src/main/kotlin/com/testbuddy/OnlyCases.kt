package com.testbuddy

public fun Suite.only(prefixes: List<String>): Suite {
    if (prefixes.isEmpty()) return this

    fun isKept(id: String) = prefixes.any { prefix ->
        id == prefix ||
            id.startsWith("$prefix-") ||
            id.startsWith("$prefix.")
    }

    // A selection naming nothing (a typo) would run no case and pass, so it is refused.
    val named = (automated.map { it.id } + manual.map { it.id })

    prefixes.forEach { prefix ->
        val isKnown = named.any { id ->
            id == prefix ||
                id.startsWith("$prefix-") ||
                id.startsWith("$prefix.")
        }

        require(isKnown) { "No case is named $prefix" }
    }

    return withCases(automated.filter { isKept(it.id) }, manual.filter { isKept(it.id) })
}
