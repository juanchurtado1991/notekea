package app.notekea.feature.clips.presentation

import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.clips.domain.clip.ClipStep
import app.notekea.feature.clips.domain.section.SectionLinks
import app.notekea.feature.clips.domain.section.SectionStep

data class ClipDialogState(
    val isOpen: Boolean = false,
    val url: String = "",
    val step: ClipStep? = null,
    val error: PageProblem? = null,
    val hasWriteFailed: Boolean = false,
    val section: SectionLinks? = null,
    val sectionSummary: String? = null,
    val progress: SectionStep.Clipping? = null
) {
    val isAsking: Boolean get() =
        section != null &&
            step == null &&
            progress == null

    private val isStepRunning: Boolean get() =
        step != null &&
            step !is ClipStep.Done &&
            step !is ClipStep.Failed

    val isBusy: Boolean get() = progress != null || isStepRunning
    val canClip: Boolean get() = url.isNotBlank() && !isBusy
}
