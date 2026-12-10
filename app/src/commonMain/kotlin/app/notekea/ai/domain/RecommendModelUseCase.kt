package app.notekea.ai.domain

/**
 * Picks the chat model for this machine: the largest Notekea measured ([ChatModel.isTested]) that [ChatModel.fits]
 * its memory or its GPU, and the smallest when none does, so the person has nothing technical to choose.
 */
class RecommendModelUseCase {
    operator fun invoke(catalog: ModelCatalog, hardware: Hardware): ChatModel = catalog
        .models
        .lastOrNull {
            it.isTested && it.fits(hardware = hardware)
        } ?: catalog.models.first()
}
