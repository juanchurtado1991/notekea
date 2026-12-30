package app.notekea.ai.domain

class RecommendModelUseCase {
    operator fun invoke(catalog: ModelCatalog, hardware: Hardware): ChatModel = catalog
        .models
        .lastOrNull {
            it.isTested && it.fits(hardware)
        } ?: catalog.models.first()
}
