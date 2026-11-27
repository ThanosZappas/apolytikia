#!/usr/bin/env python3
"""Build a provisional year file from an earlier year, until saint.gr serves the new year.

    python3 -I scraper/provisional_year.py --from 2026 --to 2027

- Fixed-date hymns keep their month and day.
- Hymns that depend on Pascha (Triodion and Pentecostarion: Sundays of Lent, Lazarus Saturday,
  Palm Sunday, Holy Week, Pascha, Ζωοδόχος Πηγή, Thomas Sunday, the Fathers before Pentecost,
  Pentecost…) move by the difference between the two years' Pascha dates.
- Άγιος Γεώργιος (23 April) moves to Easter Monday when it falls before Pascha.
- The file is marked "provisional"; running scraper/build.py for that year replaces it.
Writes data/<to>.json and data/reports/<to>-provisional.md.
"""
import argparse
import json
import re
from datetime import date, datetime, timedelta
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent

# Names of Pascha-dependent hymns and feasts. Only looked for between the start of the Triodion
# and All Saints, so fixed saints with similar words (e.g. Αγία Κυριακή in July) are not caught.
MOVABLE = re.compile(r"Κυριακή|Μεγάλ[ηο] |ΠΑΣΧΑ|Πάσχα|Ανάστασ|Λαζάρου|Βαΐων|Ζωοδόχ|Αναλήψ|Πεντηκοστ|"
                     r"Αγίου Πνεύματος|Οικουμενικ|Σπηλαιώτισσ")
ST_GEORGE = re.compile(r"Άγιος Γεώργιος ο Μεγαλομάρτυρας")


def orthodox_pascha(year):
    """Orthodox Pascha on the civil (Gregorian) calendar, valid 1900-2099 (Meeus' Julian computus)."""
    a, b, c = year % 4, year % 7, year % 19
    d = (19 * c + 15) % 30
    e = (2 * a + 4 * b - d + 34) % 7
    month, day = divmod(d + e + 114, 31)
    return date(year, month, day + 1) + timedelta(days=13)


def window(year):
    """Triodion start (Publican and Pharisee) to All Saints, the span of Pascha-dependent feasts."""
    pascha = orthodox_pascha(year)
    return pascha - timedelta(days=70), pascha + timedelta(days=56)


def is_movable(d, name, year):
    start, end = window(year)
    return start <= d <= end and bool(MOVABLE.search(name))


def build(src_year, dst_year, data_dir=REPO / "data"):
    src = json.loads((data_dir / f"{src_year}.json").read_text(encoding="utf-8"))
    shift = (orthodox_pascha(dst_year) - orthodox_pascha(src_year).replace(year=dst_year)).days
    days = {}
    for d in (date(dst_year, 1, 1) + timedelta(n) for n in range((date(dst_year + 1, 1, 1) - date(dst_year, 1, 1)).days)):
        days[d] = {"movable": [], "fixed": []}
    moved = []
    for day in src["days"]:
        d = date.fromisoformat(day["date"])
        for hymn in day["hymns"]:
            try:
                same_day = d.replace(year=dst_year)
            except ValueError:  # 29 February into a common year
                same_day = date(dst_year, 2, 28)
            if is_movable(d, hymn["name"], src_year):
                target = same_day + timedelta(days=shift)
                days[target]["movable"].append(hymn)
                moved.append((d, target, hymn["name"], "moves with Pascha"))
            elif ST_GEORGE.search(hymn["name"]) and same_day < orthodox_pascha(dst_year):
                target = orthodox_pascha(dst_year) + timedelta(days=1)
                days[target]["movable"].append(hymn)
                moved.append((d, target, hymn["name"], "falls before Pascha: kept on Easter Monday"))
            else:
                days[same_day]["fixed"].append(hymn)

    out_days = []
    for d, parts in sorted(days.items()):
        hymns = [dict(h) for h in parts["movable"] + parts["fixed"]]
        for order, hymn in enumerate(hymns):
            hymn["order"] = order
        out_days.append({"date": d.isoformat(), "month": d.month, "day": d.day, "hymns": hymns})

    feasts, moved_feasts = [], []
    for f in src.get("feasts", []):
        d = date(src_year, f["month"], f["day"])
        movable = is_movable(d, f["name"], src_year)
        target = d.replace(year=dst_year) + timedelta(days=shift if movable else 0)
        feasts.append({"month": target.month, "day": target.day, "name": f["name"]})
        if movable:
            moved_feasts.append((target, f["name"]))
    feasts.sort(key=lambda f: (f["month"], f["day"]))

    generated_at = datetime.now().astimezone().isoformat(timespec="seconds")
    dataset = {
        "schemaVersion": 1,
        "year": dst_year,
        "source": src["source"],
        "generatedAt": generated_at,
        "provisional": True,
        "provisionalFrom": src_year,
        "days": out_days,
        "feasts": feasts,
    }
    (data_dir / f"{dst_year}.json").write_text(json.dumps(dataset, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")

    lines = [f"# Provisional {dst_year}, built from {src_year}\n",
             f"Generated {generated_at} by scraper/provisional_year.py. saint.gr serves only its current year, "
             f"so until it shows {dst_year} this file is built from {src_year}: fixed-date hymns keep their date; "
             f"Pascha-dependent ones move with Pascha ({orthodox_pascha(src_year)} → {orthodox_pascha(dst_year)}, "
             f"{shift:+d} days). Running `scraper/build.py --year {dst_year}` replaces it.\n",
             f"## Hymns moved ({len(moved)})\n", "| From | To | Hymn | Why |", "|---|---|---|---|"]
    lines += [f"| {a} | {b} | {n.replace('|', '/')} | {why} |" for a, b, n, why in moved]
    movable_days = {b for _, b, _, why in moved if why == "moves with Pascha"}
    clashes = [(d, [h["name"] for h in days[d]["fixed"]]) for d in sorted(movable_days) if days[d]["fixed"]]
    lines += ["", f"## To check: fixed saints on a moved feast day ({len(clashes)})\n",
              "They are kept after the feast's hymn; the Church may transfer some of them (e.g. a saint on Palm "
              "Sunday or in Holy Week). Nothing is invented: the real scrape decides.\n",
              "| Date | Kept after the feast |", "|---|---|"]
    lines += [f"| {d} | {' · '.join(n.replace('|', '/') for n in names)} |" for d, names in clashes]
    hymn_days = {b for _, b, _, _ in moved}
    missing = [(d, name) for d, name in moved_feasts if d not in hymn_days]
    lines += ["", f"## Movable feasts without a hymn ({len(missing)})\n",
              f"saint.gr had no apolytikion for these in {src_year} either.\n"]
    lines += [f"- {d} {name}" for d, name in missing]
    lines += ["", f"## Feasts with a cross in the calendar ({len(feasts)})\n", "| Date | Feast |", "|---|---|"]
    lines += [f"| {dst_year}-{f['month']:02d}-{f['day']:02d} | {f['name']} |" for f in feasts]
    (data_dir / "reports" / f"{dst_year}-provisional.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    return dataset, moved


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--from", dest="src", type=int, required=True)
    ap.add_argument("--to", dest="dst", type=int, required=True)
    args = ap.parse_args()
    dataset, moved = build(args.src, args.dst)
    print(f"{args.dst}: {sum(len(d['hymns']) for d in dataset['days'])} hymns, {len(moved)} moved, "
          f"{len(dataset['feasts'])} feasts")


if __name__ == "__main__":
    main()
