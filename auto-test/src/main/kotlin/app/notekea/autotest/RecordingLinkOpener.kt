package app.notekea.autotest

import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkAddress
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.LinkProblem

class RecordingLinkOpener : LinkOpener {
    val opened = mutableListOf<String>()

    override suspend fun open(address: String): Outcome<Unit, LinkProblem> {
        if (LinkAddress.isLocal(address)) return Outcome.Failure(LinkProblem.LOCAL)
        opened += address
        return Outcome.Success(Unit)
    }
}
