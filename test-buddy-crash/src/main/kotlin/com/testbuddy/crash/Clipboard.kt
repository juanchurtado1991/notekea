package com.testbuddy.crash

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

/** Puts [text] on the system clipboard. */
public fun copyToClipboard(text: String) {
    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
}
