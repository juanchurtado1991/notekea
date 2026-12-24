package app.notekea.core.notes.data

import org.apache.lucene.analysis.ar.ArabicAnalyzer
import org.apache.lucene.analysis.bg.BulgarianAnalyzer
import org.apache.lucene.analysis.bn.BengaliAnalyzer
import org.apache.lucene.analysis.ca.CatalanAnalyzer
import org.apache.lucene.analysis.ckb.SoraniAnalyzer
import org.apache.lucene.analysis.cz.CzechAnalyzer
import org.apache.lucene.analysis.da.DanishAnalyzer
import org.apache.lucene.analysis.de.GermanAnalyzer
import org.apache.lucene.analysis.el.GreekAnalyzer
import org.apache.lucene.analysis.en.EnglishAnalyzer
import org.apache.lucene.analysis.es.SpanishAnalyzer
import org.apache.lucene.analysis.et.EstonianAnalyzer
import org.apache.lucene.analysis.eu.BasqueAnalyzer
import org.apache.lucene.analysis.fa.PersianAnalyzer
import org.apache.lucene.analysis.fi.FinnishAnalyzer
import org.apache.lucene.analysis.fr.FrenchAnalyzer
import org.apache.lucene.analysis.ga.IrishAnalyzer
import org.apache.lucene.analysis.gl.GalicianAnalyzer
import org.apache.lucene.analysis.hi.HindiAnalyzer
import org.apache.lucene.analysis.hu.HungarianAnalyzer
import org.apache.lucene.analysis.hy.ArmenianAnalyzer
import org.apache.lucene.analysis.id.IndonesianAnalyzer
import org.apache.lucene.analysis.it.ItalianAnalyzer
import org.apache.lucene.analysis.lt.LithuanianAnalyzer
import org.apache.lucene.analysis.lv.LatvianAnalyzer
import org.apache.lucene.analysis.ne.NepaliAnalyzer
import org.apache.lucene.analysis.nl.DutchAnalyzer
import org.apache.lucene.analysis.no.NorwegianAnalyzer
import org.apache.lucene.analysis.pt.PortugueseAnalyzer
import org.apache.lucene.analysis.ro.RomanianAnalyzer
import org.apache.lucene.analysis.ru.RussianAnalyzer
import org.apache.lucene.analysis.sr.SerbianAnalyzer
import org.apache.lucene.analysis.sv.SwedishAnalyzer
import org.apache.lucene.analysis.ta.TamilAnalyzer
import org.apache.lucene.analysis.te.TeluguAnalyzer
import org.apache.lucene.analysis.tr.TurkishAnalyzer

/** Every language Lucene has common words and word endings for, by its ISO code. */
internal object NoteLanguages {
    val all: List<NoteLanguage> by lazy {
        listOf(
            NoteLanguage("ar", ArabicAnalyzer.getDefaultStopSet(), ::ArabicAnalyzer),
            NoteLanguage("bg", BulgarianAnalyzer.getDefaultStopSet(), ::BulgarianAnalyzer),
            NoteLanguage("bn", BengaliAnalyzer.getDefaultStopSet(), ::BengaliAnalyzer),
            NoteLanguage("ca", CatalanAnalyzer.getDefaultStopSet(), ::CatalanAnalyzer),
            NoteLanguage("ckb", SoraniAnalyzer.getDefaultStopSet(), ::SoraniAnalyzer),
            NoteLanguage("cs", CzechAnalyzer.getDefaultStopSet(), ::CzechAnalyzer),
            NoteLanguage("da", DanishAnalyzer.getDefaultStopSet(), ::DanishAnalyzer),
            NoteLanguage("de", GermanAnalyzer.getDefaultStopSet(), ::GermanAnalyzer),
            NoteLanguage("el", GreekAnalyzer.getDefaultStopSet(), ::GreekAnalyzer),
            NoteLanguage("en", EnglishAnalyzer.getDefaultStopSet(), ::EnglishAnalyzer),
            NoteLanguage("es", SpanishAnalyzer.getDefaultStopSet(), ::SpanishAnalyzer),
            NoteLanguage("et", EstonianAnalyzer.getDefaultStopSet(), ::EstonianAnalyzer),
            NoteLanguage("eu", BasqueAnalyzer.getDefaultStopSet(), ::BasqueAnalyzer),
            NoteLanguage("fa", PersianAnalyzer.getDefaultStopSet(), ::PersianAnalyzer),
            NoteLanguage("fi", FinnishAnalyzer.getDefaultStopSet(), ::FinnishAnalyzer),
            NoteLanguage("fr", FrenchAnalyzer.getDefaultStopSet(), ::FrenchAnalyzer),
            NoteLanguage("ga", IrishAnalyzer.getDefaultStopSet(), ::IrishAnalyzer),
            NoteLanguage("gl", GalicianAnalyzer.getDefaultStopSet(), ::GalicianAnalyzer),
            NoteLanguage("hi", HindiAnalyzer.getDefaultStopSet(), ::HindiAnalyzer),
            NoteLanguage("hu", HungarianAnalyzer.getDefaultStopSet(), ::HungarianAnalyzer),
            NoteLanguage("hy", ArmenianAnalyzer.getDefaultStopSet(), ::ArmenianAnalyzer),
            NoteLanguage("id", IndonesianAnalyzer.getDefaultStopSet(), ::IndonesianAnalyzer),
            NoteLanguage("it", ItalianAnalyzer.getDefaultStopSet(), ::ItalianAnalyzer),
            NoteLanguage("lt", LithuanianAnalyzer.getDefaultStopSet(), ::LithuanianAnalyzer),
            NoteLanguage("lv", LatvianAnalyzer.getDefaultStopSet(), ::LatvianAnalyzer),
            NoteLanguage("ne", NepaliAnalyzer.getDefaultStopSet(), ::NepaliAnalyzer),
            NoteLanguage("nl", DutchAnalyzer.getDefaultStopSet(), ::DutchAnalyzer),
            NoteLanguage("no", NorwegianAnalyzer.getDefaultStopSet(), ::NorwegianAnalyzer),
            NoteLanguage("pt", PortugueseAnalyzer.getDefaultStopSet(), ::PortugueseAnalyzer),
            NoteLanguage("ro", RomanianAnalyzer.getDefaultStopSet(), ::RomanianAnalyzer),
            NoteLanguage("ru", RussianAnalyzer.getDefaultStopSet(), ::RussianAnalyzer),
            NoteLanguage("sr", SerbianAnalyzer.getDefaultStopSet(), ::SerbianAnalyzer),
            NoteLanguage("sv", SwedishAnalyzer.getDefaultStopSet(), ::SwedishAnalyzer),
            NoteLanguage("ta", TamilAnalyzer.getDefaultStopSet(), ::TamilAnalyzer),
            NoteLanguage("te", TeluguAnalyzer.getDefaultStopSet(), ::TeluguAnalyzer),
            NoteLanguage("tr", TurkishAnalyzer.getDefaultStopSet(), ::TurkishAnalyzer)
        )
    }
}
