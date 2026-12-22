package app.notekea.clips.presentation

import app.notekea.clips.domain.ClipStep
import app.notekea.clips.domain.SectionLinks
import app.notekea.clips.domain.SectionStep
import app.notekea.core.web.domain.PageProblem

/**
 * The clip dialog: whether it [isOpen], the [url] typed, the [step] of the clip under way, why it failed, and the
 * [section] it asks about before clipping it too, then the [progress] through its pages.
 */
data class ClipDialogState(
    val isOpen: Boolean = false,
    val url: String = "",
    val step: ClipStep? = null,
    val error: PageProblem? = null,
    // The page was clipped but the vault refused its note (a full or read-only disk): said in the dialog, left open.
    val hasWriteFailed: Boolean = false,
    // The pages the page links under its own path: the dialog asks whether to clip them too.
    val section: SectionLinks? = null,
    // What the section offers, in a sentence the model wrote; none without a model.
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
