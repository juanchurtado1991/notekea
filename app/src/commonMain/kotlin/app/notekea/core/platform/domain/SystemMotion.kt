package app.notekea.core.platform.domain

/** Read once at startup; false where it cannot be read. */
interface SystemMotion {
    suspend fun isReduced(): Boolean
}
