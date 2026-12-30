package app.notekea.feature.ai.presentation.manager

import app.notekea.core.llm.domain.ModelSize

data class ModelRow(
    val size: ModelSize,
    val name: String,
    val downloadBytes: Long,
    val isInstalled: Boolean,
    val fits: Boolean,
    val minimumMemoryGb: Int,
    val isTested: Boolean = true,
    val runsOnGpu: Boolean = true
)
