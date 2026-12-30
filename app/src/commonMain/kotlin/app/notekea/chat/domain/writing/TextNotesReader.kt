package app.notekea.chat.domain.writing

interface TextNotesReader {
    fun readNotes(json: String): List<Pair<String, String>>?
}
