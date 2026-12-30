package app.notekea.core.ui.links

import app.notekea.core.platform.domain.LinkProblem

data class LinkOpeningState(val problem: LinkProblem? = null, val asked: String? = null)
