package app.notekea.core.platform.domain

interface SystemAccent {
    suspend fun read(): Long?
}
