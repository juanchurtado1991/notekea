package app.notekea.feature.ai.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class ModelCatalogJson(val models: List<ChatModelJson>, val reranker: ModelFileJson)
