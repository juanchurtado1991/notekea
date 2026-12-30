package app.notekea.core.ui.menu

import app.notekea.core.ui.window.WindowDialog
import app.notekea.core.ui.window.WindowDialogs
import java.awt.Desktop

class SystemAppMenu(private val dialogs: WindowDialogs) {
    fun install() {
        if (!Desktop.isDesktopSupported()) return
        val desktop = Desktop.getDesktop()

        if (desktop.isSupported(Desktop.Action.APP_ABOUT)) {
            desktop.setAboutHandler { dialogs.show(WindowDialog.ABOUT) }
        }

        if (desktop.isSupported(Desktop.Action.APP_PREFERENCES)) {
            desktop.setPreferencesHandler { dialogs.show(WindowDialog.SETTINGS) }
        }
    }
}
