package app.notekea.core.llm.domain

import kotlinx.coroutines.flow.Flow

fun interface ModelReadinessSource {
    /** The readiness now, then again each time the model in use changes or an installation ends. */
    fun observe(): Flow<ModelReadiness>
}
