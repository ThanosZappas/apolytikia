import unittest
from datetime import date

from report import build_report

TEXT_A = "Τὴν λαμπρὰν ξυνωρίδα τῶν μαρτύρων τιμήσωμεν ὥσπερ συζυγίαν ἀρίστην καὶ κλειτὴν καὶ " \
         "θεόφρονα· τὸν θεῖον Γαλακτίωνα πιστοί, ὁμοῦ σὺν Ἐπιστήμῃ τῇ σεμνῇ."
TEXT_SHORT = "Ταχὺ προκατάλαβε."


def hymn(order, name, tone, text, link="/1/saint.aspx"):
    return {"order": order, "name": name, "toneLine": tone, "text": text, "link": link}


class ReportTest(unittest.TestCase):
    def setUp(self):
        days = [
            {"date": "2026-01-01", "hymns": [hymn(0, "Α", "Ἦχος α’.", TEXT_A)], "warnings": []},
            {"date": "2026-01-02", "hymns": [], "warnings": ["no hymn box"]},
            {"date": "2026-01-03", "hymns": [
                hymn(0, "Β", "", TEXT_A + " Β"),
                hymn(1, "Γ", "Ήχος δ'.", TEXT_SHORT, link="/feast/x.aspx"),
            ], "warnings": []},
            {"date": "2026-01-04", "hymns": [hymn(0, "Α", "Ἦχος α’.", TEXT_A)], "warnings": []},
        ]
        findings = [{"date": "2026-01-01", "order": 0, "field": "text", "kind": "lookalike-fixed",
                     "before": "Tὴν", "after": "Τὴν", "detail": "U+0054 …", "changed": True}]
        feasts = [("Εορτή Α", "/1/saint.aspx", date(2026, 1, 1)),
                  ("Εορτή Χ", "/99/saint.aspx", date(2026, 1, 4))]
        self.md = build_report(2026, days, findings, "2026-11-05T21:00:00+02:00", feasts)

    def section(self, title):
        start = self.md.index(f"## {title}")
        end = self.md.find("\n## ", start + 1)
        return self.md[start:end if end != -1 else None]

    def test_zero_hymn_day_listed(self):
        self.assertIn("2026-01-02", self.section("Days with zero hymns"))

    def test_missing_tone_line_listed(self):
        s = self.section("Missing tone lines")
        self.assertIn("2026-01-03", s)
        self.assertNotIn("2026-01-01", s)

    def test_short_text_listed(self):
        self.assertIn(TEXT_SHORT, self.section("Suspiciously short texts"))

    def test_duplicate_across_days(self):
        s = self.section("Same text on more than one day")
        self.assertIn("2026-01-01", s)
        self.assertIn("2026-01-04", s)

    def test_feast_without_its_hymn(self):
        s = self.section("Major feasts without their own hymn")
        self.assertIn("Εορτή Χ", s)
        self.assertNotIn("Εορτή Α", s)

    def test_unusual_tone_line_and_monotonic_text(self):
        s = self.section("Tone lines not starting with")
        self.assertIn("Ήχος δ'.", s)  # monotonic Ή
        self.assertNotIn("Ἦχος α’.", s)
        s = self.section("Texts without any breathing mark")
        self.assertIn("2026-01-03", s)  # TEXT_SHORT has no breathing marks
        self.assertNotIn("2026-01-01", s)

    def test_non_saint_link_and_warning_and_fix(self):
        self.assertIn("/feast/x.aspx", self.section("Names not linking to a saint page"))
        self.assertIn("no hymn box", self.section("Page / parser warnings"))
        self.assertIn("Tὴν", self.section("Latin lookalikes fixed"))


if __name__ == "__main__":
    unittest.main()
