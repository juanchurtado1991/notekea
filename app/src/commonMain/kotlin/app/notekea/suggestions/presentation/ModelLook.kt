package app.notekea.suggestions.presentation

/** Where the look with the model is: not asked, asking, or why it could not answer. */
enum class ModelLook {
    READY,
    LOOKING,

    /** No model past the small one: the small one told agreeing facts as contradicting (measured). */
    NO_MODEL,

    FAILED
}
