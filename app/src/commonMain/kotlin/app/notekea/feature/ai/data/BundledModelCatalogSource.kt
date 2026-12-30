package app.notekea.feature.ai.data

import app.notekea.core.common.AppDispatchers
import app.notekea.feature.ai.domain.ModelCatalog
import app.notekea.feature.ai.domain.ModelCatalogSource
import app.notekea.resources.Res
import com.ghost.serialization.Ghost
import kotlinx.coroutines.withContext

class BundledModelCatalogSource(private val dispatchers: AppDispatchers) : ModelCatalogSource {
    private var catalog: ModelCatalog? = null

    override suspend fun load(): ModelCatalog = catalog ?: withContext(dispatchers.io) {
        Ghost.deserialize<ModelCatalogJson>(Res.readBytes(CATALOG_PATH).decodeToString()).toDomain()
    }.also { catalog = it }

    private companion object {
        const val CATALOG_PATH = "files/model-catalog.json"
    }
}
