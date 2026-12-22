package app.notekea.core.appearance.domain

interface WindowBoundsStore {
    /** Null before it was ever kept. */
    suspend fun bounds(): WindowBounds?

    suspend fun save(bounds: WindowBounds)
}
