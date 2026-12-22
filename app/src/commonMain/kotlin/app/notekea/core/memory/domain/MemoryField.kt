package app.notekea.core.memory.domain

/**
 * Settings' simple memory fields: each one line under its [section], starting with its [prefix], so the chat reads it
 * like any other line.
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
