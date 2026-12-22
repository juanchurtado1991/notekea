package app.notekea.core.logging.domain

class FakeTextClipboard : TextClipboard {
    val copied = mutableListOf<String>()

    override fun copy(text: String) {
        copied += text
    }
}
