package app.notekea.query.domain

/** Reads the query the model wrote as JSON ([QueryPrompt.SCHEMA]), names not checked yet. */
fun interface QueryJsonReader {
    fun read(json: String): VaultQuery?
}
