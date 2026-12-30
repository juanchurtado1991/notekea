package app.notekea.feature.ai.domain

interface ModelCatalogSource {
    suspend fun load(): ModelCatalog
}
