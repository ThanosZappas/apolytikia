package gr.apolytikia.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class GreekHyphenationTest {
    /** Shows soft hyphens as "-" for readable expectations. */
    private fun h(word: String) = GreekHyphenation.hyphenateWord(word).replace(GreekHyphenation.SOFT_HYPHEN, '-')

    @Test fun `cluster that can start a word stays together`() = assertEquals("Χρι-στοῦ", h("Χριστοῦ"))

    @Test fun `double consonants split`() {
        assertEquals("ἄγ-γε-λος", h("ἄγγελος"))
        assertEquals("Ἐκ-κλη-σίας", h("Ἐκκλησίας")) // ί|α would split two vowels
    }

    @Test fun `never between vowels, and two letters each side`() {
        assertEquals("ἐνιαυ-τοῦ", h("ἐνιαυτοῦ")) // not ἐ-νιαυ…: one letter would be left alone
        assertEquals("ὑμῶν", h("ὑμῶν")) // ὑ alone would be one letter
        assertEquals("πρε-σβεύει", h("πρεσβεύει"))
    }

    @Test fun `iota subscript and capitals`() {
        assertEquals("Θεο-τό-κῳ", h("Θεοτόκῳ"))
        assertEquals("ΘΕΟ-ΤΟ-ΚΟΣ", h("ΘΕΟΤΟΚΟΣ"))
    }

    @Test fun `short words, punctuation and non-Greek untouched`() {
        assertEquals("καὶ", h("καὶ"))
        assertEquals("ABCDEF", h("ABCDEF"))
        assertEquals("Χρι-στοῦ· σῶ-σον", GreekHyphenation.hyphenate("Χριστοῦ· σῶσον").replace(GreekHyphenation.SOFT_HYPHEN, '-'))
    }

    @Test fun `removing soft hyphens gives back the original`() {
        val text = "Ἀπόστολοι Ἅγιοι, πρεσβεύσατε τῷ ἐλεήμονι Θεῷ, ἵνα πταισμάτων ἄφεσιν παράσχῃ ταῖς ψυχαῖς ἡμῶν."
        assertEquals(text, GreekHyphenation.hyphenate(text).replace(GreekHyphenation.SOFT_HYPHEN.toString(), ""))
    }
}
