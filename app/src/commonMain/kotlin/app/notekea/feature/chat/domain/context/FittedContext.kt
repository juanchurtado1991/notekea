package app.notekea.feature.chat.domain.context

data class FittedContext(val entries: List<String>, val dropped: Int) {
    val hidden: Set<Int> get() = (0 until dropped).toSet()
}
