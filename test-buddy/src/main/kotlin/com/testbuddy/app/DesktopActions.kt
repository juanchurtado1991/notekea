package com.testbuddy.app

import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.nio.file.Path

internal object DesktopActions {
    fun open(folder: Path) {
        runCatching { Desktop.getDesktop().open(folder.toFile()) }
    }

    fun pickPicture(title: String): Path? {
        val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
        dialog.isVisible = true
        val name = dialog.file ?: return null
        return Path.of(dialog.directory, name)
    }
}
