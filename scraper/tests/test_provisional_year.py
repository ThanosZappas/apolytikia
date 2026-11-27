import unittest
from datetime import date

from provisional_year import is_movable, orthodox_pascha, window


class PaschaTest(unittest.TestCase):
    def test_known_dates(self):
        # Orthodox Pascha, civil calendar.
        self.assertEqual(orthodox_pascha(2024), date(2024, 5, 5))
        self.assertEqual(orthodox_pascha(2025), date(2025, 4, 20))
        self.assertEqual(orthodox_pascha(2026), date(2026, 4, 12))
        self.assertEqual(orthodox_pascha(2027), date(2027, 5, 2))
        self.assertEqual(orthodox_pascha(2028), date(2028, 4, 16))

    def test_window_runs_from_publican_to_all_saints(self):
        self.assertEqual(window(2026), (date(2026, 2, 1), date(2026, 6, 7)))


class MovableTest(unittest.TestCase):
    def test_triodion_and_pentecostarion_names_move(self):
        for d, name in [(date(2026, 4, 12), "ΑΓΙΟ ΠΑΣΧΑ"), (date(2026, 4, 6), "Μεγάλη Δευτέρα - Ιωσήφ του Παγκάλου"),
                        (date(2026, 4, 17), "Ζωοδόχος Πηγή"), (date(2026, 3, 1), "Α΄ Κυριακή των Νηστειών"),
                        (date(2026, 5, 24), "Αγίων Τριακοσίων δέκα οκτώ (318) Πατέρων της Α' Οικουμενικής")]:
            self.assertTrue(is_movable(d, name, 2026), name)

    def test_fixed_saints_stay(self):
        self.assertFalse(is_movable(date(2026, 4, 23), "Άγιος Γεώργιος ο Μεγαλομάρτυρας", 2026))
        self.assertFalse(is_movable(date(2026, 5, 3), "Αγία Ξενία η Μεγαλομάρτυρας", 2026))  # not «Μεγάλη »
        self.assertFalse(is_movable(date(2026, 7, 7), "Αγία Κυριακή η Μεγαλομάρτυς", 2026))  # outside the window
        self.assertFalse(is_movable(date(2026, 3, 25), "Ευαγγελισμός της Υπεραγίας Θεοτόκου", 2026))


if __name__ == "__main__":
    unittest.main()
