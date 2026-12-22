package app.notekea.ai.presentation

import app.notekea.core.llm.domain.ModelSize

/**
 * A chat model as Settings → AI model shows it: its [downloadBytes], whether it [isInstalled], whether it [fits]
 * this computer, which needs [minimumMemoryGb] otherwise, and whether Notekea measured it ([isTested]).
 */
data class ModelRow(
    val size: ModelSize,
    val name: String,
    val downloadBytes: Long,
    val isInstalled: Boolean,
    val fits: Boolean,
    val minimumMemoryGb: Int,
    val isTested: Boolean = true
)
