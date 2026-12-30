package app.notekea.feature.clips.domain.clip

import app.notekea.core.web.domain.PageProblem

sealed interface ClipStep {
    data object Fetching : ClipStep

    data class Writing(val title: String) : ClipStep

    data object Checking : ClipStep

    data class Done(val clip: WebClip) : ClipStep

    data class Failed(val error: PageProblem) : ClipStep
}
