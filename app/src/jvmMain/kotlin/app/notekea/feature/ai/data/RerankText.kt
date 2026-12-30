package app.notekea.feature.ai.data

/** llama.cpp refuses a pair longer than the reranker's context, and that text then scores nothing. */
internal object RerankText {
    fun fitted(query: String, text: String, context: Int, tokensOf: (String) -> Int): String {
        val room = context - PAIR_TOKENS
        var kept = text
        var tokens = tokensOf("$query $kept")

        while (tokens > room && kept.isNotEmpty()) {
            val fitting = kept.length.toLong() * room * CUT_PERCENT / (tokens.toLong() * PERCENT)
            kept = kept.take(fitting.toInt())
            tokens = tokensOf("$query $kept")
        }

        return kept
    }

    private const val PAIR_TOKENS = 16
    private const val CUT_PERCENT = 90
    private const val PERCENT = 100
}
