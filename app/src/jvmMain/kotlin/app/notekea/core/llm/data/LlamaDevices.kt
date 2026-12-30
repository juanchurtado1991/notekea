package app.notekea.core.llm.data

import co.touchlab.kermit.Logger
import net.ladenthin.llama.RpcServer

object LlamaDevices {
    private val logger = Logger.withTag(LOG_TAG)

    /** False with a card whose library does not open here, as on a Linux older than it needs. */
    fun hasGpu(nativeFolder: String): Boolean {
        LlamaParameters.extractTo(nativeFolder)

        return try {
            val devices: List<String> = RpcServer.servedDevices()
            devices.any { it != PROCESSOR }
        } catch (error: LinkageError) {
            logger.w { NOT_LOADED_MESSAGE + error::class.simpleName }
            false
        }
    }

    private const val LOG_TAG = "LlamaDevices"
    private const val NOT_LOADED_MESSAGE = "The AI's library did not load: "
    private const val PROCESSOR = "CPU"
}
