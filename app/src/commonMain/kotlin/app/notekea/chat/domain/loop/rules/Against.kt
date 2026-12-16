package app.notekea.chat.domain.loop.rules

/** How a correction stands when the move it holds is one another rule asked for. */
internal enum class Against {
    /** It gives way: the model does what it was asked to. */
    YIELDS,

    /** It is a step on the way there, and asks for that step. */
    COMES_FIRST,

    /** It is not against the move, only against how this call is written: put right, the call goes on. */
    CORRECTS
}
