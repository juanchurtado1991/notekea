package app.notekea.core.llm.domain

import kotlinx.coroutines.flow.Flow

fun interface ModelReadinessSource {
    fun observe(): Flow<ModelReadiness>
}
