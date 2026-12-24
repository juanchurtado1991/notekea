package app.notekea.core.notes.data

import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.CharArraySet

/** One language as Lucene knows it: its [code], the words any text in it holds ("the", "de") and how it reads them. */
internal class NoteLanguage(
    val code: String,
    val commonWords: CharArraySet,
    analyzerWithout: (CharArraySet) -> Analyzer
) {
    // No word is dropped: a question of common words alone still finds the note that says them.
    val analyzer: Analyzer = analyzerWithout(CharArraySet.EMPTY_SET)
}
