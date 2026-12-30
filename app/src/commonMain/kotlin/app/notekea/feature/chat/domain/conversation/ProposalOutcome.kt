package app.notekea.feature.chat.domain.conversation

enum class ProposalOutcome {
    PROPOSED,
    DONE,
    CANCELLED,

    UNDONE,
    FAILED,
    PART_DONE,
    PART_UNDONE
}
