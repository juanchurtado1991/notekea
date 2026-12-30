package app.notekea.feature.ai.presentation.manager

import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize

data class ModelManagerState(
    val isLoading: Boolean = true,
    val hasLoadFailed: Boolean = false,
    val hasChangeFailed: Boolean = false,
    val memoryGb: Int = 0,
    val leastMemoryGb: Int = 0,
    val models: List<ModelRow> = emptyList(),
    val recommended: ModelSize? = null,
    val active: ModelSize? = null,
    val session: InstallSession<ModelSize>? = null,
    val rerankerBytes: Long = 0,
    val isRerankerInstalled: Boolean = false,
    val folder: String = "",
    val isOtherSizesShown: Boolean = false,
    val isPowerfulShown: Boolean = false,
    val pendingDelete: ModelSize? = null
) {
    val featured: ModelSize? get() = active ?: session?.item ?: recommended

    val isAnyFitting: Boolean get() = models.isEmpty() || recommended != null

    val missingRerankerBytes: Long get() = if (isRerankerInstalled) 0L else rerankerBytes

    fun downloadBytesOf(row: ModelRow): Long = (if (row.isInstalled) 0L else row.downloadBytes) + missingRerankerBytes

    fun rowOf(size: ModelSize?): ModelRow? = models.firstOrNull { it.size == size }
}
