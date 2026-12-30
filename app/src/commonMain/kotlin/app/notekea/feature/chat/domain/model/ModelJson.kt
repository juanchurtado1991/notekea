package app.notekea.feature.chat.domain.model

interface ModelJson {
    /** Null when it is no object, or one cut short. */
    fun fields(json: String): Map<String, String>?

    fun quoted(text: String): String
}
