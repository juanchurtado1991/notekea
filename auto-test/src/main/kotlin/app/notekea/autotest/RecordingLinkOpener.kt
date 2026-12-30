package app.notekea.autotest

import app.notekea.core.common.Outcome
import app.notekea.core.platform.domain.LinkAddress
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.LinkProblem
import java.util.concurrent.CopyOnWriteArrayList

/** The app adds to it on its threads while the case reads it on its own. */
class RecordingLinkOpener : LinkOpener {
    val opened = CopyOnWriteArrayList<String>()

    override suspend fun open(address: String): Outcome<Unit, LinkProblem> {
        if (LinkAddress.isLocal(address)) return Outcome.Failure(LinkProblem.LOCAL)
        opened += address
        return Outcome.Success(Unit)
    }
}
