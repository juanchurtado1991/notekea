package app.notekea.core.appearance.domain

interface UiZoomStore {
    suspend fun scale(): Float

    suspend fun setScale(scale: Float)
}
