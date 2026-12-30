package app.notekea.editor.domain

sealed interface CompressStep {
    data class Downloading(val fraction: Float) : CompressStep

    data class Compressing(val fraction: Float) : CompressStep

    data class Done(val path: String) : CompressStep

    data class Failed(val error: CompressError) : CompressStep
}
