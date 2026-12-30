package app.notekea.query.domain

fun interface QueryJsonReader {
    fun read(json: String): VaultQuery?
}
