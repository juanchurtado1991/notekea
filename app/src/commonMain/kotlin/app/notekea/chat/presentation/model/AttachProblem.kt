package app.notekea.chat.presentation.model

/**
 * What to say of the files dropped on the chat: not a kind Notekea reads, none of its text read, or several dropped
 * of which only the first was taken.
 */
enum class AttachProblem { UNSUPPORTED, UNREADABLE, ONE_AT_A_TIME }
