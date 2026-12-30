package app.notekea.feature.meetings.data

internal interface SoundTrack : AutoCloseable {
    /** False once the device is gone. */
    val isOpen: Boolean

    /**
     * All that was heard since the last time, waiting a moment for it. Whoever listens sees a gap when it is less than
     * the time that went by, so what a stall left waiting must come whole.
     */
    fun next(): ByteArray
}
