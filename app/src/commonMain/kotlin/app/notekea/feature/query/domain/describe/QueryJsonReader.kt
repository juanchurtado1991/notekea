package app.notekea.feature.query.domain.describe

import app.notekea.feature.query.domain.VaultQuery

fun interface QueryJsonReader {
    fun read(json: String): VaultQuery?
}
