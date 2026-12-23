package app.notekea.chat.domain.frame

/** What settled the note a task means: the code, or the model's own pick. */
enum class FrameReason {
    /** The code: the task writes a word of one note's name or folder alone, or the person chose it when asked. */
    NAMES,

    /** The code: a line of the person's memory names one note of the set ("Laura" is [[Laura Castro]]). */
    MEMORY,

    /** The code: one note of the set is open, or the chat's last answer worked on it. */
    TALKED,

    /** The model, asked which shown note the task is about, when no set fits its words. */
    PICK,

    /** The model, which marked each entry of the note yes or no, and the code, which counted the marks. */
    ENTRY,

    /** Nothing was settled: the person chooses, or the task means several things, every one, or none. */
    NONE
}
