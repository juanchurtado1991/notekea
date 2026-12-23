package app.notekea.autotest

import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.LinkProblem

/** Opening a web link, in a case: it records the address instead of opening the browser. */
class RecordingLinkOpener : LinkOpener {
    val opened = mutableListOf<String>()

    override suspend fun open(address: String): Outcome<Unit, LinkProblem> {
        opened += address
        return Outcome.Success(Unit)
    }
}
