import unicodedata
import unittest

from hygiene import clean, fix_lookalikes


class LookalikeTest(unittest.TestCase):
    def test_latin_capital_t_in_greek_word_is_fixed(self):
        value = "Tὴν λαμπρὰν ξυνωρίδα"  # Latin T (U+0054), as on saint.gr for 5 Nov
        cleaned, findings = clean(value)
        self.assertEqual(cleaned, "Τὴν λαμπρὰν ξυνωρίδα")
        self.assertEqual(cleaned[0], "Τ")
        fixes = [f for f in findings if f["kind"] == "lookalike-fixed"]
        self.assertEqual(len(fixes), 1)
        self.assertEqual((fixes[0]["before"], fixes[0]["after"]), ("Tὴν", "Τὴν"))
        self.assertTrue(fixes[0]["changed"])

    def test_latin_letter_with_accent_is_fixed_via_base_letter(self):
        self.assertEqual(fix_lookalikes("λóγος"), "λόγος")  # Latin o + acute -> omicron + tonos

    def test_latin_v_u_i_are_fixed(self):
        # As found on saint.gr in 2026 (26 Oct, 28 Oct, 16 Sep).
        self.assertEqual(fix_lookalikes("ἐv"), "ἐν")
        self.assertEqual(fix_lookalikes("ἀvuμνοῦμεν"), "ἀνυμνοῦμεν")
        self.assertEqual(fix_lookalikes("ἐiς"), "ἐίς")  # dotted i -> ί, as decided

    def test_latin_i_that_already_has_an_accent_keeps_only_that_accent(self):
        self.assertEqual(fix_lookalikes("λí"), "λί")  # í -> ί, not a double accent

    def test_latin_letter_without_twin_is_reported_not_fixed(self):
        value = "Χριsτός"
        cleaned, findings = clean(value)
        self.assertEqual(cleaned, value)
        self.assertEqual([f["kind"] for f in findings], ["mixed-script-unfixed"])
        self.assertFalse(findings[0]["changed"])

    def test_latin_only_word_is_reported_not_changed(self):
        cleaned, findings = clean("Κατέβασμα mp3")
        self.assertEqual(cleaned, "Κατέβασμα mp3")
        self.assertEqual([f["kind"] for f in findings], ["non-greek-word"])

    def test_clean_greek_text_has_no_findings(self):
        value = "Ἦχος α’. Τῆς ἐρήμου πολίτης."
        cleaned, findings = clean(value)
        self.assertEqual(cleaned, value)
        self.assertEqual(findings, [])


class NfcTest(unittest.TestCase):
    def test_oxia_becomes_tonos_and_is_logged(self):
        value = "άγιος"  # alpha with oxia
        cleaned, findings = clean(value)
        self.assertEqual(cleaned, "άγιος")
        self.assertEqual(findings[0]["kind"], "nfc")
        self.assertIn("U+1F71→U+03AC ×1", findings[0]["detail"])

    def test_decomposed_input_is_composed(self):
        value = unicodedata.normalize("NFD", "Ἦχος")
        cleaned, findings = clean(value)
        self.assertEqual(cleaned, unicodedata.normalize("NFC", value))
        self.assertEqual(len(cleaned), 4)
        self.assertEqual(findings[0]["kind"], "nfc")


if __name__ == "__main__":
    unittest.main()
