package app.notekea.core.notes.domain

/** Languages whose words have no endings: a word looks like itself alone, its accents aside. */
class FakeWordForms : WordForms {
    override fun readerOf(texts: List<String>): WordReader = WordReader { setOf(TextFolder.fold(it)) }
}
