package app.notekea.feature.ai.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.platform.data.HeldSetting
import app.notekea.feature.ai.domain.ActiveModelStore
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsActiveModelStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : ActiveModelStore {
    private val held = HeldSetting(
        dispatchers,
        { Kept(ModelSize.fromId(settings.getStringOrNull(ACTIVE_KEY))) },
        ::write
    )

    override fun observe(): Flow<ModelSize?> = held.observe().map { it.size }

    override suspend fun save(size: ModelSize?) = held.update { Kept(size) }

    private fun write(kept: Kept) {
        if (kept.size == null) {
            settings.remove(ACTIVE_KEY)
        } else {
            settings.putString(ACTIVE_KEY, kept.size.id)
        }
    }

    private data class Kept(val size: ModelSize?)

    private companion object {
        const val ACTIVE_KEY = "models.active"
    }
}
