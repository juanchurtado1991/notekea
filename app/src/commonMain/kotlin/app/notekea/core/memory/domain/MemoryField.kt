package app.notekea.core.memory.domain

/**
 * The simple fields of Settings → Chat memory (`docs/agent-memory.md`, "How the person sets it up"): each one line of
 * the memory under its [section], starting with its [prefix], so the chat reads it as it reads every other line.
 */
enum class MemoryField(
    val section: MemorySection,
    val prefix: String
) {
    COUNTRY(MemorySection.ABOUT, "I live in "),
    CURRENCY(MemorySection.ANSWERS, "Money in "),
    LANGUAGE(MemorySection.ANSWERS, "Answer in "),
    NEW_NOTES(MemorySection.PLACES, "New notes go in the folder ")
}
