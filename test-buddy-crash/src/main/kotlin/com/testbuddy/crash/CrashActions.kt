package com.testbuddy.crash

import java.awt.Desktop
import java.io.IOException
import java.net.URI

/** Nothing is sent from here: the report leaves the computer only if the person pastes and submits it. */
internal object CrashActions {
    fun report(text: String, url: String) {
        copyToClipboard(text)

        val canBrowse = Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)

        try {
            if (canBrowse) {
                Desktop.getDesktop().browse(URI(url))
            } else {
                ProcessBuilder("xdg-open", url).start()
            }
        } catch (_: IOException) {
            // No browser could be opened; the report is on the clipboard and Copy details is still there.
        }
    }
}
