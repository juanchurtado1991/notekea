package app.notekea.feature.chat.presentation.view

internal data class DraftLine(val text: String, val change: Change = Change.NONE) {
    enum class Change { NONE, REMOVED, ADDED }
}
