package gr.apolytikia.ui.theme

import androidx.compose.ui.graphics.Color

/** The colours one palette needs, in one brightness (light or dark). */
data class PaletteColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outlineVariant: Color,
)

/** User-selectable colour palettes; each has a light and a dark variant. */
enum class Palette(val label: String, val light: PaletteColors, val dark: PaletteColors) {
    CINNABAR(
        "Κιννάβαρι",
        PaletteColors(Color(0xFF8C2A1E), Color.White, Color(0xFFF6DAD3), Color(0xFF3A0904),
            Color(0xFFFBF7F0), Color(0xFF221A16), Color(0xFFF0E7DB), Color(0xFF52443D), Color(0xFFE2D2C2)),
        PaletteColors(Color(0xFFF0A898), Color(0xFF561409), Color(0xFF6E2013), Color(0xFFFFDAD3),
            Color(0xFF1A1512), Color(0xFFEDE0D8), Color(0xFF2A221E), Color(0xFFD6C2B8), Color(0xFF4A3D36)),
    ),
    BYZANTINE_BLUE(
        "Βυζαντινό μπλε",
        PaletteColors(Color(0xFF1F3F7A), Color.White, Color(0xFFD9E2F7), Color(0xFF0A1A3A),
            Color(0xFFF6F7FB), Color(0xFF1A1D26), Color(0xFFE6EAF3), Color(0xFF424A5E), Color(0xFFD5DCEA)),
        PaletteColors(Color(0xFFA9C2F2), Color(0xFF0E2550), Color(0xFF213B6B), Color(0xFFD9E2F7),
            Color(0xFF11151F), Color(0xFFE3E7F0), Color(0xFF1C2230), Color(0xFFC0C7D8), Color(0xFF2F3A50)),
    ),
    OLIVE(
        "Ελιά",
        PaletteColors(Color(0xFF4B5E2A), Color.White, Color(0xFFDDE6C6), Color(0xFF16200A),
            Color(0xFFF7F6EE), Color(0xFF1D1E17), Color(0xFFEBEADC), Color(0xFF4A4C3C), Color(0xFFDCDCC6)),
        PaletteColors(Color(0xFFBCD08F), Color(0xFF243211), Color(0xFF384A1E), Color(0xFFDDE6C6),
            Color(0xFF15170F), Color(0xFFE5E4D8), Color(0xFF22251A), Color(0xFFC8C9B4), Color(0xFF3A3D2C)),
    ),
    GOLD(
        "Χρυσό",
        PaletteColors(Color(0xFF8A6414), Color.White, Color(0xFFF5E4B8), Color(0xFF2C1F00),
            Color(0xFFFBF6EA), Color(0xFF221C12), Color(0xFFF1E8D3), Color(0xFF5C4A2A), Color(0xFFE8D9B5)),
        PaletteColors(Color(0xFFE8C56E), Color(0xFF3E2D00), Color(0xFF5C4410), Color(0xFFF5E4B8),
            Color(0xFF18140C), Color(0xFFEFE4CF), Color(0xFF262014), Color(0xFFD8C8A6), Color(0xFF4A3E26)),
    ),
    PURPLE(
        "Πορφύρα",
        PaletteColors(Color(0xFF6A2C5E), Color.White, Color(0xFFF2D7EA), Color(0xFF2A0A24),
            Color(0xFFFAF5F8), Color(0xFF21191F), Color(0xFFF0E5EC), Color(0xFF574452), Color(0xFFE5D3DF)),
        PaletteColors(Color(0xFFE3A8D6), Color(0xFF4A1440), Color(0xFF5E2552), Color(0xFFF2D7EA),
            Color(0xFF1A1218), Color(0xFFEEE0EA), Color(0xFF281E25), Color(0xFFD4C0CE), Color(0xFF463441)),
    ),
}

enum class ThemeMode(val label: String) {
    SYSTEM("Σύστημα"),
    LIGHT("Φωτεινό"),
    DARK("Σκοτεινό"),
}
