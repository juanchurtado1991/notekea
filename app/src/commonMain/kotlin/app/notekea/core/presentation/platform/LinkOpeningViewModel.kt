package app.notekea.core.presentation.platform

import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.LinkProblem
import app.notekea.core.presentation.BaseViewModel

/** The window's links that lead outside Notekea. */
class LinkOpeningViewModel(
    private val linkOpener: LinkOpener
) : BaseViewModel<LinkOpeningState, LinkOpeningIntent, Nothing>(LinkOpeningState()) {
    override fun handleIntent(intent: LinkOpeningIntent) {
        when (intent) {
            is LinkOpeningIntent.OnOpen -> open(intent.address)
            LinkOpeningIntent.OnProblemDismiss -> reduce { it.copy(problem = null) }
        }
    }

    private fun open(address: String) {
        launchGuarded(::showUnexpected) {
            val problem = linkOpener.open(address).errorOrNull()
            reduce { it.copy(problem = problem) }
        }
    }

    private fun showUnexpected(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(problem = LinkProblem.FAILED) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error opening a link"
    }
}
