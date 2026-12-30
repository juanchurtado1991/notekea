package app.notekea.feature.meetings.domain

/** How the sound is kept (one channel of 16-bit samples, what speech models read) and the frames it is measured in. */
object SoundFrames {
    const val SAMPLES_PER_SECOND = 16_000
    const val BYTES_PER_SAMPLE = 2
    const val FRAMES_PER_SECOND = 4
    const val SAMPLES_PER_FRAME = SAMPLES_PER_SECOND / FRAMES_PER_SECOND
    const val BYTES_PER_SECOND = SAMPLES_PER_SECOND * BYTES_PER_SAMPLE
    const val BYTES_PER_FRAME = SAMPLES_PER_FRAME * BYTES_PER_SAMPLE
}
