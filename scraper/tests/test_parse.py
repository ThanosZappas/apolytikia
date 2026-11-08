import unittest
from datetime import date
from pathlib import Path

from parse import is_tone_line, parse_day, parse_feast_calendar, parse_greek_date

FIXTURES = Path(__file__).parent / "fixtures"


def fixture(name):
    return (FIXTURES / name).read_text(encoding="utf-8")


class ParseSampleDayTest(unittest.TestCase):
    """The appendix sample: 5 Nov 2026, one hymn."""

    def setUp(self):
        self.day = parse_day(fixture("day_2026-11-05.html"))

    def test_dates(self):
        self.assertEqual(self.day.media_date, date(2026, 11, 5))
        self.assertEqual(self.day.feast_date, date(2026, 11, 5))
        self.assertEqual(self.day.warnings, [])

    def test_single_hymn_fields(self):
        self.assertEqual(len(self.day.hymns), 1)
        hymn = self.day.hymns[0]
        self.assertEqual(hymn.order, 0)
        self.assertEqual(hymn.name, "Άγιοι Γαλακτίων και Επιστήμη")
        self.assertEqual(hymn.link, "/2888/saint.aspx")
        self.assertEqual(hymn.tone_line, "Ἦχος α’. Τῆς ἐρήμου πολίτης.")
        self.assertTrue(hymn.text.startswith("Tὴν λαμπρὰν ξυνωρίδα"))
        self.assertTrue(hymn.text.endswith("δι' ὑμῶν πᾶσιν ἰάματα."))

    def test_media_links_and_images_dropped(self):
        text = self.day.hymns[0].text
        for unwanted in ("mp3", "Κατέβασμα", "Πηγή", "youtube", "\n"):
            self.assertNotIn(unwanted, text)


class ParseTwoHymnDayTest(unittest.TestCase):
    """5 Jan 2026: two hymns, the second hidden behind a tab on the site."""

    def setUp(self):
        self.day = parse_day(fixture("day_2026-01-05.html"))

    def test_order_is_page_order(self):
        self.assertEqual([h.order for h in self.day.hymns], [0, 1])
        self.assertEqual(
            [h.name for h in self.day.hymns],
            ["Άγιοι Θεόπεμπτος και Θεωνάς", "Οσία Συγκλητική"],
        )

    def test_tone_lines(self):
        self.assertEqual(
            [h.tone_line for h in self.day.hymns],
            ["Ἦχος δ'. Ὁ ὑψωθεὶς ἐν τῷ Σταυρῷ.", "Ἦχος δ'. Ταχὺ προκατάλαβε."],
        )

    def test_dates(self):
        self.assertEqual(self.day.media_date, date(2026, 1, 5))
        self.assertEqual(self.day.feast_date, date(2026, 1, 5))


class ParseEdgeCasesTest(unittest.TestCase):
    def setUp(self):
        self.html = fixture("day_2026-11-05.html")

    def test_missing_tone_line_keeps_text(self):
        html = self.html.replace("Ἦχος α’. Τῆς ἐρήμου πολίτης.<br /><br />", "")
        self.assertNotEqual(html, self.html)
        hymn = parse_day(html).hymns[0]
        self.assertEqual(hymn.tone_line, "")
        self.assertTrue(hymn.text.startswith("Tὴν λαμπρὰν"))

    def test_single_br_inside_text_becomes_newline(self):
        html = self.html.replace("τιμήσωμεν ὥσπερ", "τιμήσωμεν<br />ὥσπερ")
        self.assertIn("τιμήσωμεν\nὥσπερ", parse_day(html).hymns[0].text)

    def test_page_without_hymn_box(self):
        day = parse_day("<html><body><h2>Στις 5 Ιανουαρίου 2026 εορτάζουν:</h2></body></html>")
        self.assertEqual(day.hymns, [])
        self.assertIsNone(day.media_date)
        self.assertEqual(day.feast_date, date(2026, 1, 5))


class GreekDateTest(unittest.TestCase):
    def test_header_formats(self):
        self.assertEqual(parse_greek_date("Πέμπτη, 05 Νοεμβρίου 2026"), date(2026, 11, 5))
        self.assertEqual(parse_greek_date("Στις 1 Μαΐου 2026 εορτάζουν:"), date(2026, 5, 1))
        self.assertEqual(parse_greek_date("Σήμερα 5 Νοεμβρίου 2026 εορτάζουν:"), date(2026, 11, 5))

    def test_invalid(self):
        self.assertIsNone(parse_greek_date("31 Φεβρουαρίου 2026"))
        self.assertIsNone(parse_greek_date("χωρίς ημερομηνία"))

    def test_tone_line_detection(self):
        self.assertTrue(is_tone_line("Ἦχος πλ. δ'."))
        self.assertTrue(is_tone_line("Ήχος α'."))
        self.assertTrue(is_tone_line("'Ηχος α'. Τῆς ἐρήμου πολίτης"))  # as on saint.gr, 12 Apr
        self.assertFalse(is_tone_line("Τὴν λαμπρὰν ξυνωρίδα"))


class FeastCalendarTest(unittest.TestCase):
    def test_rows(self):
        html = (
            '<table><thead><tr><th>Εορτή</th><th>Ημερομηνία Εορτής</th></tr></thead><tbody>'
            '<tr> <td class="w3-left"><a href="/1083/saint.aspx">Αγία Θεοφάνεια</a></td>'
            ' <td class="w3-center"><a href="/1083/saint.aspx">06/01/2026</a></td> </tr>'
            '</tbody></table>'
        )
        self.assertEqual(parse_feast_calendar(html),
                         [("Αγία Θεοφάνεια", "/1083/saint.aspx", date(2026, 1, 6))])


if __name__ == "__main__":
    unittest.main()
