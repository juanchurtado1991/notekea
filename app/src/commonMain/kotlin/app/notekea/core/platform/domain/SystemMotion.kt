package app.notekea.core.platform.domain

interface SystemMotion {
    suspend fun isReduced(): Boolean
}
