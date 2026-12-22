package app.notekea.ai.domain

class FakeModelCatalogSource(
    private val catalog: ModelCatalog = ModelCatalogs.catalog
) : ModelCatalogSource {
    override suspend fun load(): ModelCatalog = catalog
}
