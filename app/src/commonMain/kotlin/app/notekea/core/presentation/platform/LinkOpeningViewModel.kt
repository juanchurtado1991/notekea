package app.notekea.core.presentation.platform

import app.notekea.core.platform.domain.LinkAddress
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.LinkProblem
import app.notekea.core.presentation.BaseViewModel

/** The window's links that lead outside Notekea. */
class LinkOpeningViewModel(
    private val linkOpener: LinkOpener
) : BaseViewModel<LinkOpeningState, LinkOpeningIntent, Nothing>(LinkOpeningState()) {
    override fun handleIntent(intent: LinkOpeningIntent) {
        when (intent) {
            is LinkOpeningIntent.OnOpen -> openOrAsk(intent.address)
            LinkOpeningIntent.OnConfirm -> confirm()
            LinkOpeningIntent.OnCancel -> reduce { it.copy(asked = null) }
            LinkOpeningIntent.OnProblemDismiss -> reduce { it.copy(problem = null) }
        }
    }

    private fun openOrAsk(address: String) {
        val written = LinkAddress.encoded(address.trim())
        if (!LinkAddress.needsYes(written)) return open(address)
        reduce { it.copy(problem = null, asked = written) }
    }

    private fun confirm() {
        val address = state.value.asked ?: return
        reduce { it.copy(asked = null) }
        open(address)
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
