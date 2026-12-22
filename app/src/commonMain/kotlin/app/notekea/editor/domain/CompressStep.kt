package app.notekea.editor.domain

/** Where compressing a video stands: downloading FFmpeg the first time, then compressing, then done. */
sealed interface CompressStep {
    data class Downloading(val fraction: Float) : CompressStep

    /** [fraction] of the video's length so far. */
    data class Compressing(val fraction: Float) : CompressStep

    /** The compressed copy at [path], to attach in place of the video. */
    data class Done(val path: String) : CompressStep

    data class Failed(val error: CompressError) : CompressStep
}
