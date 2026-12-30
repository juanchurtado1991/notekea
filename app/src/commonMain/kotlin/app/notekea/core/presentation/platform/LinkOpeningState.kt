package app.notekea.core.presentation.platform

import app.notekea.core.platform.domain.LinkProblem

data class LinkOpeningState(val problem: LinkProblem? = null, val asked: String? = null)
