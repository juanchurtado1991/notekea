package app.notekea.core.platform.domain

import app.notekea.core.common.Outcome

interface LinkOpener {
    suspend fun open(address: String): Outcome<Unit, LinkProblem>
}
