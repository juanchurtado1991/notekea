package app.notekea.core.presentation.platform

import app.notekea.core.platform.domain.LinkProblem

/**
 * [problem] is why the last link clicked was not opened, until it is dismissed or another opens; [asked] the address
 * that opens only with the person's yes.
 */
data class LinkOpeningState(
    val problem: LinkProblem? = null,
    val asked: String? = null
)
