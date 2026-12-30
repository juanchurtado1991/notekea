package app.notekea.feature.ai.data

import app.notekea.feature.ai.domain.ModelSetup
import net.ladenthin.llama.LlamaModel

class LoadedLlama(
    val setup: ModelSetup,
    val chat: LlamaModel,
    val reranker: LlamaModel
) : AutoCloseable {
    val room = TokenRoom(setup.contextTokens * setup.slots, setup.slots)

    override fun close() {
        chat.close()
        reranker.close()
    }
}
