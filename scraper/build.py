#!/usr/bin/env python3
"""Build data/<year>.json and its validation report from saint.gr.

saint.gr only serves the current year: /MM/DD/index.aspx shows that date in the
year the site is currently on. Run this once the site has rolled over to --year.

    python3 -I scraper/build.py --year 2026            # fetch missing pages, then build
    python3 -I scraper/build.py --year 2026 --offline  # rebuild from cache only
"""
import argparse
import csv
import json
import sys
from datetime import date, datetime, timedelta
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from fetch import FetchError, Fetcher  # noqa: E402
from hygiene import clean  # noqa: E402
from parse import parse_day, parse_feast_calendar  # noqa: E402
from report import build_report  # noqa: E402

BASE_URL = "https://www.saint.gr"
REPO = Path(__file__).resolve().parent.parent
SCHEMA_VERSION = 1
# saint.gr's own lists of major feasts with their dates in the current year.
FEAST_CALENDARS = ("calendardodekaorto", "calendardespotikes", "calendartheomitorikes")
# Hymns the site lists under the wrong saint; reviewed by hand.
EXCLUSIONS = Path(__file__).resolve().parent / "exclusions.json"
# Field corrections for errors on the site (e.g. a wrong tone); reviewed by hand.
CORRECTIONS = Path(__file__).resolve().parent / "corrections.json"
# Joins the names of saints that share one hymn on the same day.
NAME_SEPARATOR = " · "


class DateMismatch(Exception):
    pass


def day_url(d):
    return f"{BASE_URL}/{d:%m}/{d:%d}/index.aspx"


def check_page_date(html, expected):
    parsed = parse_day(html)
    found = {x for x in (parsed.media_date, parsed.feast_date) if x is not None}
    if found != {expected}:
        raise DateMismatch(
            f"page for {expected} shows {sorted(str(x) for x in found) or 'no date'}; "
            "saint.gr only serves its current year"
        )
    return parsed


def fetch_feasts(fetcher, year):
    """[(name, link, date)] from saint.gr's feast calendars, deduplicated."""
    def validate(html):
        years = {d.year for _, _, d in parse_feast_calendar(html)}
        if years != {year}:
            raise DateMismatch(f"feast calendar lists years {sorted(years)}, expected {year}")

    feasts = {}
    for page in FEAST_CALENDARS:
        html = fetcher.get(f"{BASE_URL}/{page}.aspx", f"feasts/{page}.html", validate=validate)
        validate(html)
        for name, link, d in parse_feast_calendar(html):
            feasts[(d, link)] = name
    return [(name, link, d) for (d, link), name in sorted(feasts.items())]


def feast_days(feasts):
    """One entry per date, first listed name: [{month, day, name}], in date order."""
    by_date = {}
    for name, _link, d in sorted(feasts, key=lambda f: f[2]):
        by_date.setdefault(d, name)
    return [{"month": d.month, "day": d.day, "name": name} for d, name in sorted(by_date.items())]


def apply_exclusions(d, hymns, exclusions, used, actions):
    kept = []
    for hymn in hymns:
        rule = next((i for i, x in enumerate(exclusions)
                     if x["monthDay"] == f"{d:%m-%d}" and x["link"] == hymn["link"]
                     and hymn["text"].startswith(x["textStartsWith"])), None)
        if rule is None:
            kept.append(hymn)
            continue
        used.add(rule)
        actions.append({"date": d.isoformat(), "action": "excluded", "order": hymn["order"],
                        "name": hymn["name"], "detail": exclusions[rule]["reason"]})
    return kept


def apply_corrections(d, hymns, corrections, used, actions):
    """Replace a field's exact text with the corrected text; only when it still reads as recorded."""
    for hymn in hymns:
        for i, c in enumerate(corrections):
            if c["monthDay"] == f"{d:%m-%d}" and c["link"] == hymn["link"] and hymn.get(c["field"]) == c["from"]:
                hymn[c["field"]] = c["to"]
                used.add(i)
                actions.append({"date": d.isoformat(), "action": "corrected", "order": hymn["order"],
                                "name": hymn["name"], "detail": f'{c["field"]}: {c["from"]} → {c["to"]} ({c["reason"]})'})
    return hymns


def merge_identical(d, hymns, actions):
    """Keep the first copy of each text, joining the names of later copies onto it."""
    merged, names = [], []
    for hymn in hymns:
        index = next((i for i, m in enumerate(merged) if m["text"] == hymn["text"]), None)
        if index is None:
            merged.append(dict(hymn))
            names.append([hymn["name"]])
            continue
        if hymn["name"] not in names[index]:
            names[index].append(hymn["name"])
        detail = f"same text as #{merged[index]['order']}"
        if hymn["toneLine"] != merged[index]["toneLine"]:
            detail += f"; its tone line differed: {hymn['toneLine']}"
        actions.append({"date": d.isoformat(), "action": "merged", "order": hymn["order"],
                        "name": hymn["name"], "detail": detail})
    for hymn, hymn_names in zip(merged, names):
        hymn["name"] = NAME_SEPARATOR.join(hymn_names)
    return merged


def dates_of(year):
    d = date(year, 1, 1)
    while d.year == year:
        yield d
        d += timedelta(days=1)


def build(year, offline=False, limit=None, data_dir=REPO / "data"):
    fetcher = Fetcher(data_dir / "cache" / str(year), offline=offline)
    exclusions = json.loads(EXCLUSIONS.read_text(encoding="utf-8"))
    corrections = json.loads(CORRECTIONS.read_text(encoding="utf-8"))
    used_exclusions, used_corrections, actions = set(), set(), []
    days, findings = [], []
    for i, d in enumerate(dates_of(year)):
        if limit is not None and i >= limit:
            break
        html = fetcher.get(day_url(d), f"{d:%m-%d}.html", validate=lambda h, d=d: check_page_date(h, d))
        parsed = check_page_date(html, d)
        hymns = []
        for raw in parsed.hymns:
            hymn = {"order": raw.order}
            for key, value in (("name", raw.name), ("toneLine", raw.tone_line), ("text", raw.text)):
                cleaned, found = clean(value)
                hymn[key] = cleaned
                findings += [dict(f, date=d.isoformat(), order=raw.order, field=key) for f in found]
            hymn["link"] = raw.link
            hymns.append(hymn)
        hymns = apply_exclusions(d, hymns, exclusions, used_exclusions, actions)
        hymns = apply_corrections(d, hymns, corrections, used_corrections, actions)
        hymns = merge_identical(d, hymns, actions)
        for order, hymn in enumerate(hymns):
            hymn["order"] = order
        warnings = parsed.warnings + [f"#{h.order}: {n}" for h in parsed.hymns for n in h.notes]
        days.append({"date": d.isoformat(), "month": d.month, "day": d.day,
                     "hymns": hymns, "warnings": warnings})
        print(f"{d}  {len(hymns)} hymn(s)  [network requests so far: {fetcher.network_requests}]",
              flush=True)

    feasts = fetch_feasts(fetcher, year) if limit is None else []
    generated_at = datetime.now().astimezone().isoformat(timespec="seconds")
    dataset = {
        "schemaVersion": SCHEMA_VERSION,
        "year": year,
        "source": BASE_URL,
        "generatedAt": generated_at,
        "days": [{k: v for k, v in day.items() if k != "warnings"} for day in days],
        # Great feasts of this year (incl. movable ones), from saint.gr's own feast calendars.
        "feasts": feast_days(feasts),
    }
    reports = data_dir / "reports"
    reports.mkdir(parents=True, exist_ok=True)
    (data_dir / f"{year}.json").write_text(
        json.dumps(dataset, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    (reports / f"{year}.md").write_text(
        build_report(year, days, findings, generated_at, feasts, actions,
                     [x for i, x in enumerate(exclusions) if i not in used_exclusions],
                     [x for i, x in enumerate(corrections) if i not in used_corrections]),
        encoding="utf-8")
    with open(reports / f"{year}-hygiene.tsv", "w", encoding="utf-8", newline="") as f:
        writer = csv.writer(f, delimiter="\t", lineterminator="\n")
        writer.writerow(["date", "order", "field", "kind", "changed", "before", "after", "detail"])
        for x in findings:
            writer.writerow([x["date"], x["order"], x["field"], x["kind"], x["changed"],
                             x["before"], x["after"], x["detail"]])
    return dataset


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--year", type=int, required=True)
    ap.add_argument("--offline", action="store_true", help="use cached pages only")
    ap.add_argument("--limit", type=int, help="only the first N days (for trying it out)")
    args = ap.parse_args()
    try:
        build(args.year, offline=args.offline, limit=args.limit)
    except (FetchError, DateMismatch) as e:
        sys.exit(f"error: {e}")


if __name__ == "__main__":
    main()
