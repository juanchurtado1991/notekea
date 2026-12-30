package app.notekea.core.memory.domain

enum class MemoryField(val section: MemorySection, val prefix: String) {
    COUNTRY(MemorySection.ABOUT, "I live in "),
    CURRENCY(MemorySection.ANSWERS, "Money in "),
    LANGUAGE(MemorySection.ANSWERS, "Answer in "),
    NEW_NOTES(MemorySection.PLACES, "New notes go in the folder ")
}
