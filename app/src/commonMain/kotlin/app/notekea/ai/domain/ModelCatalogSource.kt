package app.notekea.ai.domain

interface ModelCatalogSource {
    suspend fun load(): ModelCatalog
}
