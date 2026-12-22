package app.notekea.core.domain.markdown

/** [title] is the one written, or the type capitalized when there is none. */
data class CalloutHeader(
    val kind: CalloutKind,
    val title: String,
    val fold: CalloutFold
)
