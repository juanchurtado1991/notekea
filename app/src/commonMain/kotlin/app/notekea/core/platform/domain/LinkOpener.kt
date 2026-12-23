package app.notekea.core.platform.domain

import app.notekea.core.domain.Outcome

/** Opens an address outside Notekea, with the app the system has for it (the browser, the mail, Obsidian…). */
interface LinkOpener {
    suspend fun open(address: String): Outcome<Unit, LinkProblem>
}
