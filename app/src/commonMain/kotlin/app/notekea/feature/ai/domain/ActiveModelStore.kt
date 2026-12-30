package app.notekea.feature.ai.domain

import app.notekea.core.llm.domain.ModelSize
import kotlinx.coroutines.flow.Flow

interface ActiveModelStore {
    fun observe(): Flow<ModelSize?>

    suspend fun save(size: ModelSize?)
}
