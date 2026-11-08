package gr.apolytikia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DatasetParserTest {

    private val sample = """
        {"schemaVersion": 1, "year": 2026, "days": [
          {"date": "2026-01-05", "month": 1, "day": 5, "hymns": [
            {"order": 0, "name": "Α", "toneLine": "Ἦχος δ'.", "text": "κείμενο\nδεύτερη", "link": "/583/saint.aspx"},
            {"order": 1, "name": "Β", "toneLine": "", "text": "β", "link": "/582/saint.aspx"}
          ]},
          {"date": "2026-12-31", "month": 12, "day": 31, "hymns": []}
        ]}
    """.trimIndent()

    @Test fun `parses hymns in order`() {
        val parsed = DatasetParser.parse(sample)
        assertEquals(2026, parsed.year)
        assertEquals(2, parsed.dayCount)
        assertEquals(
            listOf(
                HymnEntity(2026, 1, 5, 0, "Α", "Ἦχος δ'.", "κείμενο\nδεύτερη"),
                HymnEntity(2026, 1, 5, 1, "Β", "", "β"),
            ),
            parsed.hymns,
        )
    }

    @Test fun `files without a feast list still parse`() =
        assertEquals(emptyList<FeastEntity>(), DatasetParser.parse(sample).feasts)

    @Test fun `rejects an unknown schema`() {
        assertThrows(IllegalArgumentException::class.java) {
            DatasetParser.parse(sample.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2"))
        }
    }

    @Test fun `rejects out of order hymns`() {
        assertThrows(IllegalArgumentException::class.java) {
            DatasetParser.parse(sample.replace("\"order\": 1", "\"order\": 5"))
        }
    }

    /** The real bundled file, as produced by scraper/build.py. */
    @Test fun `bundled 2026 data`() {
        val file = File("../data/2026.json")
        assertTrue("run from the app module: ${file.absolutePath}", file.exists())
        val parsed = DatasetParser.parse(file.readText())
        assertEquals(2026, parsed.year)
        assertEquals(365, parsed.dayCount)
        assertEquals(466, parsed.hymns.size)
        val byDay = parsed.hymns.groupBy { it.month to it.day }
        assertEquals(364, byDay.size) // 31 Dec has no hymn after review
        assertTrue(byDay.values.all { day -> day.map { it.position } == day.indices.toList() })
        assertTrue(parsed.hymns.all { it.name.isNotBlank() && it.text.isNotBlank() })
        // Great feasts from saint.gr's calendars, incl. movable ones at their 2026 dates.
        assertEquals(22, parsed.feasts.size)
        assertTrue(FeastEntity(2026, 12, 25, "Η κατά σάρκα γέννησις του Κυρίου Ιησού Χριστού") in parsed.feasts)
        assertTrue(parsed.feasts.any { it.month == 4 && it.day == 12 }) // Pascha 2026
    }
}
