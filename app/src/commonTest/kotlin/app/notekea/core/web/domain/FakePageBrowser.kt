package app.notekea.core.web.domain

class FakePageBrowser : PageBrowser {
    private var keepers = 0
    var openings = 0
        private set

    val isOpen: Boolean get() = keepers > 0

    override suspend fun <T> kept(block: suspend () -> T): T {
        if (keepers++ == 0) openings++

        try {
            return block()
        } finally {
            keepers--
        }
    }
}
