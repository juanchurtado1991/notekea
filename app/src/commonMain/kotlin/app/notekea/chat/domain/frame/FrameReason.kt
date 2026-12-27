package app.notekea.chat.domain.frame

/** What settled the note a task means: the code, or the model's own pick. */
enum class FrameReason {
    /**
     * The task's words: the code found a word of one note's name or folder alone, or the model picked the one note they
     * fit; or the person chose it when asked.
     */
    NAMES,

    /** A name of the person's memory the task says means one note of the set ("Laura" is [[Laura Castro]]). */
    MEMORY,

    /** The code: one note of the set is open, or the chat's last answer worked on it. */
    TALKED,

    /**
     * The model, asked which note the task is about: when no set fits its words, or the set holds things of several
     * kinds, or the rest of the request names one of it.
     */
    PICK,

    /** Nothing was settled: the person chooses, or the task means several things, every one, or none. */
    NONE
}
