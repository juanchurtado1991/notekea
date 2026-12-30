package app.notekea.autotest

import app.notekea.core.logging.domain.TextClipboard

class RecordingTextClipboard : TextClipboard {
    @Volatile
    var copied: String? = null
        private set

    @Volatile
    var copies: Int = 0
        private set

    override fun copy(text: String) {
        copied = text
        copies++
    }
}
