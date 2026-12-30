package app.notekea.core.llm.data

import net.ladenthin.llama.parameters.ModelParameters
import java.nio.file.Files
import java.nio.file.Path

object LlamaParameters {
    /** No GPU device unless on GPU: llama.cpp otherwise keeps one in use with no layers, costing gigabytes. */
    fun of(modelPath: String, isOnGpu: Boolean): ModelParameters {
        val parameters = ModelParameters()
            .setModel(modelPath)
            .setLogVerbosity(ERRORS_ONLY)

        return if (isOnGpu) parameters else parameters.setDevices(NO_DEVICES)
    }

    /** Call before a model loads. */
    fun extractTo(nativeFolder: String) {
        System.setProperty(NATIVE_FOLDER_PROPERTY, Files.createDirectories(Path.of(nativeFolder)).toString())
    }

    private const val ERRORS_ONLY = 1
    private const val NO_DEVICES = "none"
    private const val NATIVE_FOLDER_PROPERTY = "net.ladenthin.llama.tmpdir"
}
