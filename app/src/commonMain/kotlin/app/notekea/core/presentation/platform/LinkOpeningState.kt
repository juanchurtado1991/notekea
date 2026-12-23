package app.notekea.core.presentation.platform

import app.notekea.core.platform.domain.LinkProblem

/** Why the last link clicked was not opened, until it is dismissed or another opens. */
data class LinkOpeningState(val problem: LinkProblem? = null)
