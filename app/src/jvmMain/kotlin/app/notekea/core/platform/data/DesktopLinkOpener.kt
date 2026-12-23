package app.notekea.core.platform.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkAddress
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.LinkProblem
import co.touchlab.kermit.Logger
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException

/**
 * [LinkOpener] with [browse], the system's own opener by default, off the UI thread, as it may wait for the app. What
 * leads to this computer's files or programs is never handed to it.
 */
class DesktopLinkOpener(
    private val dispatchers: AppDispatchers,
    private val browse: (URI) -> Unit = ::browseWithSystem
) : LinkOpener {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun open(address: String): Outcome<Unit, LinkProblem> {
        val written = LinkAddress.encoded(address.trim())
        if (LinkAddress.isLocal(written)) return Outcome.Failure(LinkProblem.LOCAL)

        return withContext(dispatchers.io) {
            try {
                val uri = URI(written)
                // With no scheme, a system's opener takes it for a file's path.
                if (uri.scheme == null) failed() else Outcome.Success(browse(uri))
            } catch (_: URISyntaxException) {
                failed()
            } catch (_: IOException) {
                failed()
            } catch (_: IllegalArgumentException) {
                failed()
            } catch (_: UnsupportedOperationException) {
                failed()
            }
        }
    }

    // The address is the person's: the log says only that one failed.
    private fun failed(): Outcome<Unit, LinkProblem> {
        logger.w { FAILED_MESSAGE }
        return Outcome.Failure(LinkProblem.FAILED)
    }

    private companion object {
        const val LOG_TAG = "DesktopLinkOpener"
        const val FAILED_MESSAGE = "A link could not be opened"
        const val NO_BROWSER_MESSAGE = "No app opens links"
        const val SUCCESS = 0
        const val XDG_OPEN = "xdg-open"

        // Java finds no browser on some Linux desktops, whose own command does.
        fun browseWithSystem(uri: URI) {
            val isSupported = Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)
            if (isSupported) return Desktop.getDesktop().browse(uri)
            if (launchCommand(listOf(XDG_OPEN, uri.toString())) != SUCCESS) throw IOException(NO_BROWSER_MESSAGE)
        }
    }
}
