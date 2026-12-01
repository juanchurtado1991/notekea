package app.notekea.ai.data

/**
 * A text as the reranker reads it beside its query: whole when the pair fits the reranker's context, else its start,
 * cut until it does. llama.cpp refuses a longer pair, and its text scored nothing: a web page's paragraph of 7,400
 * tokens went unread 65 times in one run of the web exams (2026-12-01).
 */
internal object RerankText {
    /** [text] cut to fit beside [query] in [context] tokens, as [tokensOf] counts them. */
    fun fitted(query: String, text: String, context: Int, tokensOf: (String) -> Int): String {
        val room = context - PAIR_TOKENS
        var kept = text
        var tokens = tokensOf("$query $kept")

        while (tokens > room && kept.isNotEmpty()) {
            val fitting = kept.length.toLong() * room * CUT_PERCENT / (tokens.toLong() * PERCENT)
            kept = kept.take(n = fitting.toInt())
            tokens = tokensOf("$query $kept")
        }

        return kept
    }

    // The tokens the reranker adds around a pair, and the share of the fitting length kept: a margin for texts
    // whose tokens are not spread evenly, so one cut is mostly enough.
    private const val PAIR_TOKENS = 16
    private const val CUT_PERCENT = 90
    private const val PERCENT = 100
}
