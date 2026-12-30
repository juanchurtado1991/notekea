package app.notekea.feature.meetings.data

internal interface SoundTrack : AutoCloseable {
    /** False once the device is gone. */
    val isOpen: Boolean

    /** What was heard since the last time, waiting a moment for it. */
    fun next(): List<ByteArray>
}
