package app.notekea.search.eval

import java.io.File

/**
 * `smoke-data/eval/retrieval.json`: the questions a search must answer on the sample vaults, one
 * object a line. Ghost generates serializers for the app's code only, so these lines are read here.
 */
data class RetrievalEvalSet(val questions: List<RetrievalQuestion>) {
    companion object {
        const val SAMPLE_VAULT = "Sample Vault"
        const val GHOST_VAULT = "Ghost Serializer"
        private const val SET_FILE = "../smoke-data/eval/retrieval.json"
        private const val VAULTS_FOLDER = "../smoke-data/vaults"
        private const val QUESTION_START = "  {"
        private val TEXT = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"")

        fun read(): RetrievalEvalSet = RetrievalEvalSet(
            File(SET_FILE)
                .readLines()
                .filter { it.startsWith(QUESTION_START) }
                .map(::questionOf)
        )

        fun folderOf(vault: String): File = File(VAULTS_FOLDER, vault).canonicalFile

        private fun questionOf(line: String) = RetrievalQuestion(
            textsOf(line, "vault", ", \"question\"").single(),
            textsOf(line, "question", ", \"notes\"").single(),
            textsOf(line, "notes", ", \"heading\""),
            textsOf(line, "heading", "}").singleOrNull()
        )

        private fun textsOf(line: String, key: String, end: String): List<String> = TEXT
            .findAll(input = line.substringAfter("\"$key\":").substringBefore(end))
            .map { it.groupValues[1].replace("\\\"", "\"") }
            .toList()
    }
}
