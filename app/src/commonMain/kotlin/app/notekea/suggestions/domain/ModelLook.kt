package app.notekea.suggestions.domain

enum class ModelLook {
    READY,
    LOOKING,

    /** No model past the small one, which reports agreeing facts as contradicting. */
    NO_MODEL,

    FAILED
}
