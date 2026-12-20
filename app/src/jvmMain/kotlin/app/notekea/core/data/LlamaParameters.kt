package app.notekea.core.data

import net.ladenthin.llama.parameters.ModelParameters
import java.nio.file.Files
import java.nio.file.Path

/** What every java-llama.cpp model of the app loads with: the chat model, the reranker and the embedding model. */
object LlamaParameters {
    /**
     * The model at [modelPath], logging errors only, as llama.cpp's default level logs every prompt and the notes'
     * words stay out of the logs; with no GPU device unless [isOnGpu], as llama.cpp otherwise keeps one in use with no
     * layer on it, which costs gigabytes of memory (3.7, docs/performance.md).
     */
    fun of(modelPath: String, isOnGpu: Boolean): ModelParameters {
        val parameters = ModelParameters()
            .setModel(modelPath)
            .setLogVerbosity(ERRORS_ONLY)

        return if (isOnGpu) parameters else parameters.setDevices(NO_DEVICES)
    }

    /** The native library goes to [nativeFolder], made if needed, not `/tmp`: called before a model loads. */
    fun extractTo(nativeFolder: String) {
        System.setProperty(
            NATIVE_FOLDER_PROPERTY,
            Files.createDirectories(Path.of(nativeFolder)).toString()
        )
    }

    private const val ERRORS_ONLY = 1
    private const val NO_DEVICES = "none"
    private const val NATIVE_FOLDER_PROPERTY = "net.ladenthin.llama.tmpdir"
}
