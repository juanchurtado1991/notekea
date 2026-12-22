package app.notekea.core.platform.domain

/** As 0xAARRGGBB, read once at startup; null where the system has none Notekea can read (Linux). */
interface SystemAccent {
    suspend fun read(): Long?
}
