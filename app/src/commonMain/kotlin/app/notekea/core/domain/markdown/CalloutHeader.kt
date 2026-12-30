package app.notekea.core.domain.markdown

data class CalloutHeader(
    val kind: CalloutKind,
    val title: String,
    val fold: CalloutFold
)
