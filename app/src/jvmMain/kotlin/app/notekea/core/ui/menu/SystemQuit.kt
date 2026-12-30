package app.notekea.core.ui.menu

import app.notekea.core.ui.window.WindowQuit
import java.awt.Desktop
import java.awt.desktop.QuitResponse

/** macOS Quit calls System.exit and SIGTERM only runs shutdown hooks; both must save first. */
class SystemQuit(private val quit: WindowQuit) {
    fun install() {
        if (isQuitHandlerSupported()) {
            Desktop.getDesktop().setQuitHandler { _, response -> onQuit(response) }
        }

        Runtime.getRuntime().addShutdownHook(Thread(quit::finishBeforeShutdown))
    }

    fun onQuit(response: QuitResponse) {
        quit.request(response::performQuit, response::cancelQuit)
    }

    private fun isQuitHandlerSupported(): Boolean = Desktop.isDesktopSupported() &&
        Desktop.getDesktop().isSupported(Desktop.Action.APP_QUIT_HANDLER)
}
