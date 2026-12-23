package app.notekea.chat.domain.tools.work

/** What a turn is told once ([ToldOnce]): by the rules of its calls, by the loop, and by the tools that change. */
enum class Told {
    RULE,
    FIGURES,
    FIGURES_AGAIN,
    BLANK_LEFT,
    PATH_OFFERED,
    OTHER_TARGETS,
    MEMBERS_CHOSEN,
    MEMBERS_ANSWERED,
    MEMBERS_LEFT_AGAIN,
    SETTLED_QUESTION,
    UNREAD_NAMED,
    UNREAD_SEARCHED,
    PAGE_AHEAD,
    NOTE_AHEAD,
    NOT_MADE,
    MADE_BACK,
    KEPT_NOWHERE,
    ANSWER_ITEMS,
    ASKED_OTHERWISE,
    LINE_PIECE,
    SEVERAL_NOTES,
    SHARED_NAME,
    MISUSE,
    SECOND_NOTE,
    NAMESAKE,
    NEW_FOR_TARGET,
    LINES_LEFT_OUT,
    PAGE_UNCITED,
    UNWRITTEN_WORDS
}
