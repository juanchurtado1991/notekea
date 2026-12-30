package app.notekea.core.appearance.domain

interface WindowBoundsStore {
    suspend fun bounds(): WindowBounds?

    suspend fun save(bounds: WindowBounds)
}
