package com.testbuddy.crash

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

public fun copyToClipboard(text: String) {
    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
}
