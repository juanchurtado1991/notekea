package app.notekea.core.common.markdown

data class CalloutHeader(
    val kind: CalloutKind,
    val title: String,
    val fold: CalloutFold
)
