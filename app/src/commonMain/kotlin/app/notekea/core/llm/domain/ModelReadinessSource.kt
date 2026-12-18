package app.notekea.core.llm.domain

import kotlinx.coroutines.flow.Flow

/** Whether the chat model can answer, for the places that ask it something besides the chat. */
fun interface ModelReadinessSource {
    /** The readiness now, then again each time the model in use changes or an installation ends. */
    fun observe(): Flow<ModelReadiness>
}
