package app.notekea.autotest

import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap

object CaseApps {
    private val apps = ConcurrentHashMap<Path, CaseApp>()
    private val quits = ConcurrentHashMap<CaseApp, QuitRequest>()

    fun register(app: CaseApp): QuitRequest {
        apps[app.vaults] = app
        return QuitRequest().also { quits[app] = it }
    }

    fun unregister(app: CaseApp) {
        apps.remove(app.vaults, app)
        quits.remove(app)
    }

    fun of(vaults: Path): CaseApp = requireNotNull(apps[vaults]) {
        "No Notekea is running on $vaults"
    }

    fun quit(vaults: Path, whileClosed: () -> Unit): CaseApp {
        val app = of(vaults)
        requireNotNull(quits[app]).request(whileClosed)
        return app
    }
}
