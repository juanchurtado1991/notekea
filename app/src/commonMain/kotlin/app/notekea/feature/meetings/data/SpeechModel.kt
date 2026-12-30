package app.notekea.feature.meetings.data

import app.notekea.core.download.domain.DownloadFile

/** Qwen3-ASR (Apache 2.0): 30 languages, which it tells apart on its own. */
object SpeechModel {
    private const val REPOSITORY =
        "https://huggingface.co/ggml-org/Qwen3-ASR-0.6B-GGUF/resolve/b98bf4381df3b400b929dcaff0dc83b6dafe221b/"
    private const val WORDS_NAME = "Qwen3-ASR-0.6B-Q8_0.gguf"
    private const val SOUND_NAME = "mmproj-Qwen3-ASR-0.6B-Q8_0.gguf"

    val words = DownloadFile(
        WORDS_NAME,
        REPOSITORY + WORDS_NAME,
        804_749_536,
        "05c9e10cecb37f6fc0cac0e786195dba82f12c15021f0b8a09473dbf3b6f090d"
    )

    /** What turns the sound into what the model reads. */
    val sound = DownloadFile(
        SOUND_NAME,
        REPOSITORY + SOUND_NAME,
        214_392_544,
        "3b5e371a03e7d14bc1b5a66f38ff3c5eec3a99b3f96deb72b3814da9adafb16d"
    )

    val files = listOf(words, sound)
}
