package app.notekea.shell.presentation.onboarding

import app.notekea.core.ui.text.formatBytes
import app.notekea.feature.ai.presentation.manager.ModelManagerState

internal sealed interface OnboardingAi {
    data class Offer(
        val name: String,
        val size: String,
        val isSlow: Boolean = false
    ) : OnboardingAi

    data class NotEnoughMemory(val neededGb: Int, val memoryGb: Int) : OnboardingAi

    companion object {
        fun of(models: ModelManagerState): OnboardingAi? {
            if (models.active != null) return null
            if (!models.isAnyFitting) return NotEnoughMemory(models.leastMemoryGb, models.memoryGb)

            return models.rowOf(models.recommended)?.let {
                Offer(it.name, formatBytes(models.downloadBytesOf(it)), !it.runsOnGpu)
            }
        }
    }
}
