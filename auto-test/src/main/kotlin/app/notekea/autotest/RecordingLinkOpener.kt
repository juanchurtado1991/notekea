package app.notekea.autotest

import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkAddress
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.LinkProblem

/**
 * Opening a link, in a case: it records the address instead of opening the browser, and refuses a file of the computer
 * as the app's own does.
 */
class RecordingLinkOpener : LinkOpener {
    val opened = mutableListOf<String>()

    override suspend fun open(address: String): Outcome<Unit, LinkProblem> {
        if (LinkAddress.isLocal(address)) return Outcome.Failure(LinkProblem.LOCAL)
        opened += address
        return Outcome.Success(Unit)
    }
}
