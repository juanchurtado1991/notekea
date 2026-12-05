package app.notekea.chat.presentation.model

/** Why a file dropped on the chat was not taken: not a kind of document Notekea reads, or none of its text read. */
enum class AttachProblem { UNSUPPORTED, UNREADABLE }
