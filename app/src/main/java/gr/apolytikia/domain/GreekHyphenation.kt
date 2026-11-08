package gr.apolytikia.domain

import java.text.Normalizer

/**
 * Display-only hyphenation for polytonic Greek. Android's hyphenator does not split polytonic
 * words, so justified lines got stretched spaces. This inserts soft hyphens (U+00AD), which are
 * invisible unless a line actually breaks there; the stored text is never changed.
 *
 * Conservative syllable rules: break only before consonants, never between vowels. A single
 * consonant goes with the next syllable; a cluster goes with it too if a Greek word can begin
 * with it (Χρι-στοῦ), otherwise it is split (ἄγ-γε-λος, Ἐκ-κλη-σί-α). At least two letters stay
 * on each side of a break.
 */
object GreekHyphenation {
    const val SOFT_HYPHEN = '­'
    private const val MIN_SIDE = 2
    private const val VOWELS = "αεηιουω"

    /** Consonant clusters a Greek word can begin with (ancient usage), plus ζ ξ ψ alone. */
    private val ONSETS = setOf(
        "βδ", "βλ", "βρ", "γδ", "γλ", "γμ", "γν", "γρ", "δμ", "δν", "δρ", "θλ", "θμ", "θν", "θρ",
        "κλ", "κμ", "κν", "κρ", "κτ", "μν", "πλ", "πν", "πρ", "πτ", "σβ", "σθ", "σκ", "σμ", "σπ",
        "στ", "σφ", "σχ", "τλ", "τμ", "τρ", "φθ", "φλ", "φν", "φρ", "χθ", "χλ", "χμ", "χν", "χρ",
        "σκλ", "σκρ", "σπλ", "σπρ", "στρ", "σφρ", "σφλ", "σχλ",
    )

    private val WORD = Regex("""[\p{L}\p{M}]+""")

    fun hyphenate(text: String): String = WORD.replace(text) { hyphenateWord(it.value) }

    fun hyphenateWord(word: String): String {
        if (word.length < 2 * MIN_SIDE) return word
        val bases = word.map(::baseLetter)
        if (bases.any { it !in 'α'..'ω' }) return word // not a (fully) Greek word
        val vowels = bases.indices.filter { bases[it] in VOWELS }
        val breaks = mutableListOf<Int>()
        for ((v1, v2) in vowels.zipWithNext()) {
            if (v2 - v1 < 2) continue // adjacent vowels: never split
            val cluster = bases.subList(v1 + 1, v2).joinToString("").replace('ς', 'σ')
            // Keep as much of the cluster with the next syllable as forms a valid word start.
            val skip = (0 until cluster.length).first { k -> cluster.length - k == 1 || cluster.substring(k) in ONSETS }
            val at = v1 + 1 + skip
            if (at >= MIN_SIDE && word.length - at >= MIN_SIDE) breaks += at
        }
        if (breaks.isEmpty()) return word
        val out = StringBuilder(word.length + breaks.size)
        word.forEachIndexed { i, c ->
            if (i in breaks) out.append(SOFT_HYPHEN)
            out.append(c)
        }
        return out.toString()
    }

    /** The bare lowercase letter: Ἐ → ε, ῷ → ω. */
    private fun baseLetter(c: Char): Char =
        Normalizer.normalize(c.toString(), Normalizer.Form.NFD).first().lowercaseChar()
}
