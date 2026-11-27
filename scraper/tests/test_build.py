import unittest
from datetime import date

from build import (NAME_SEPARATOR, DateMismatch, apply_corrections, apply_exclusions, check_page_date,
                   merge_identical)

TEXT_JOINT = "Τῶν Ἀγγέλων τὸν βίον ἐν σαρκὶ μιμησάμενοι"
TEXT_OTHER = "Ὡς ἐννεάριθμον, τοῦ Λόγου σύνταγμα"
DAY = date(2026, 6, 12)


def hymn(order, name, text, link="/1/saint.aspx", tone="Ἦχος α’."):
    return {"order": order, "name": name, "toneLine": tone, "text": text, "link": link}


class PageDateCheckTest(unittest.TestCase):
    def test_mismatch_raises(self):
        html = "<h2>Στις 5 Ιανουαρίου 2026 εορτάζουν:</h2>"
        check_page_date(html, date(2026, 1, 5))
        with self.assertRaises(DateMismatch):
            check_page_date(html, date(2027, 1, 5))


class ExclusionTest(unittest.TestCase):
    RULES = [{"monthDay": "06-12", "link": "/2/saint.aspx", "textStartsWith": "Ὡς ἐννεάριθμον",
              "reason": "wrong saint"}]

    def test_matching_hymn_is_removed_and_logged(self):
        used, actions = set(), []
        kept = apply_exclusions(DAY, [hymn(0, "Α", TEXT_JOINT), hymn(1, "Β", TEXT_OTHER, "/2/saint.aspx")],
                                self.RULES, used, actions)
        self.assertEqual([h["name"] for h in kept], ["Α"])
        self.assertEqual(used, {0})
        self.assertEqual((actions[0]["action"], actions[0]["order"]), ("excluded", 1))

    def test_rule_needs_same_day_link_and_text(self):
        hymns = [hymn(0, "Β", TEXT_OTHER, "/3/saint.aspx"), hymn(1, "Β", TEXT_JOINT, "/2/saint.aspx")]
        used, actions = set(), []
        self.assertEqual(apply_exclusions(DAY, hymns, self.RULES, used, actions), hymns)
        self.assertEqual(apply_exclusions(date(2026, 6, 13), hymns, self.RULES, used, actions), hymns)
        self.assertEqual((used, actions), (set(), []))


class CorrectionTest(unittest.TestCase):
    RULE = [{"monthDay": "06-12", "link": "/1/saint.aspx", "field": "toneLine",
             "from": "Ἦχος α’. Θείας πίστεως.", "to": "Ἦχος γ’. Θείας πίστεως.", "reason": "tone 3"}]

    def test_field_is_corrected_and_logged(self):
        used, actions = set(), []
        hymns = apply_corrections(DAY, [hymn(0, "Α", TEXT_JOINT, tone="Ἦχος α’. Θείας πίστεως.")],
                                  self.RULE, used, actions)
        self.assertEqual(hymns[0]["toneLine"], "Ἦχος γ’. Θείας πίστεως.")
        self.assertEqual(used, {0})
        self.assertEqual(actions[0]["action"], "corrected")

    def test_text_that_no_longer_matches_is_left_alone(self):
        used, actions = set(), []
        hymns = apply_corrections(DAY, [hymn(0, "Α", TEXT_JOINT, tone="Ἦχος γ’. Θείας πίστεως.")],
                                  self.RULE, used, actions)
        self.assertEqual(hymns[0]["toneLine"], "Ἦχος γ’. Θείας πίστεως.")
        self.assertEqual((used, actions), (set(), []))


class MergeTest(unittest.TestCase):
    def test_identical_texts_merge_into_first_with_joined_names(self):
        hymns = [hymn(0, "Α", TEXT_JOINT), hymn(1, "Β", TEXT_OTHER),
                 hymn(2, "Γ", TEXT_JOINT, tone="Ἦχος α'."), hymn(3, "Α", TEXT_JOINT)]
        actions = []
        merged = merge_identical(DAY, hymns, actions)
        self.assertEqual([h["text"] for h in merged], [TEXT_JOINT, TEXT_OTHER])
        self.assertEqual(merged[0]["name"], f"Α{NAME_SEPARATOR}Γ")  # "Α" not repeated
        self.assertEqual(merged[0]["toneLine"], "Ἦχος α’.")  # first copy wins
        self.assertEqual([a["order"] for a in actions], [2, 3])
        self.assertIn("tone line differed", actions[0]["detail"])

    def test_distinct_texts_untouched(self):
        hymns = [hymn(0, "Α", TEXT_JOINT), hymn(1, "Β", TEXT_OTHER)]
        actions = []
        self.assertEqual(merge_identical(DAY, hymns, actions), hymns)
        self.assertEqual(actions, [])


if __name__ == "__main__":
    unittest.main()
