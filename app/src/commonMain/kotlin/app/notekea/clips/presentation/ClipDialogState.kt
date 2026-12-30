package app.notekea.clips.presentation

import app.notekea.clips.domain.ClipStep
import app.notekea.clips.domain.SectionLinks
import app.notekea.clips.domain.SectionStep
import app.notekea.core.web.domain.PageProblem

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
