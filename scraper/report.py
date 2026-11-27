"""Markdown validation report for one year's dataset."""
import re
import statistics
import unicodedata
from collections import Counter, defaultdict

SHORT_TEXT_CHARS = 150
SAINT_LINK = re.compile(r"^/\d+/saint\.aspx$")
COMMON_PUNCTUATION = set(" \n.,·;:!'’‘()«»-–—[]\"“”/")


def _excerpt(text, n=60):
    text = text.replace("\n", " ⏎ ")
    return text if len(text) <= n else text[:n] + "…"


def _md(s):
    return s.replace("|", "\\|")


def _unusual_chars(days):
    counts, where = Counter(), defaultdict(set)
    for day in days:
        for hymn in day["hymns"]:
            for field in ("name", "toneLine", "text"):
                for ch in hymn[field]:
                    cat = unicodedata.category(ch)
                    greek = cat[0] in "LM" and unicodedata.name(ch, "").startswith(("GREEK", "COMBINING"))
                    if greek or ch in COMMON_PUNCTUATION:
                        continue
                    counts[ch] += 1
                    where[ch].add(day["date"])
    return counts, where


def _has_breathing(text):
    decomposed = unicodedata.normalize("NFD", text)
    return "̓" in decomposed or "̔" in decomposed


def build_report(year, days, findings, generated_at, feasts=(), actions=(), unused_exclusions=(),
                 unused_corrections=()):
    """days: [{date, hymns:[{order,name,toneLine,text,link}], warnings:[...]}]
    findings: [{date, order, field, kind, before, after, detail, changed}]
    feasts: [(name, link, date)] from saint.gr's feast calendars
    actions: [{date, action, order, name, detail}] for excluded and merged hymns
    unused_exclusions: exclusion rules that matched nothing this year"""
    out = []
    w = out.append
    hymns = [(d["date"], h) for d in days for h in d["hymns"]]
    per_day = Counter(len(d["hymns"]) for d in days)

    w(f"# Validation report — {year}\n")
    w(f"Generated {generated_at} from saint.gr (\"Ακούσματα ημέρας\" box of each day page).\n")
    w("## Summary\n")
    w("| | |\n|---|---|")
    w(f"| Days | {len(days)} |")
    w(f"| Days with ≥1 hymn | {sum(1 for d in days if d['hymns'])} |")
    w(f"| Hymns | {len(hymns)} |")
    w(f"| Hymns per day | " + ", ".join(f"{k}: {v} days" for k, v in sorted(per_day.items())) + " |")
    if hymns:
        lengths = [len(h["text"]) for _, h in hymns]
        w(f"| Text length (chars) | min {min(lengths)}, median {int(statistics.median(lengths))}, max {max(lengths)} |")
    changed = [f for f in findings if f["changed"]]
    w(f"| Text changes made | {len(changed)} (see Text hygiene) |\n")

    def section(title, rows, header, empty="None."):
        w(f"## {title}\n")
        if not rows:
            w(empty + "\n")
            return
        w("| " + " | ".join(header) + " |")
        w("|" + "---|" * len(header))
        for row in rows:
            w("| " + " | ".join(_md(str(c)) for c in row) + " |")
        w("")

    section("Days with zero hymns", [(d["date"],) for d in days if not d["hymns"]], ["Date"])

    section(
        "Hymns removed (scraper/exclusions.json)",
        [(a["date"], a["order"], a["name"], a["detail"]) for a in actions if a["action"] == "excluded"],
        ["Date", "Site #", "Name", "Reason"],
    )
    section(
        "Exclusion rules that matched nothing",
        [(x["monthDay"], x["link"], x["textStartsWith"]) for x in unused_exclusions],
        ["Month-day", "Link", "Text starts"],
    )
    section(
        "Corrections applied (scraper/corrections.json)",
        [(a["date"], a["order"], a["name"], a["detail"]) for a in actions if a["action"] == "corrected"],
        ["Date", "#", "Name", "Change"],
    )
    section(
        "Correction rules that matched nothing (the site may have fixed it)",
        [(x["monthDay"], x["link"], x["field"], x["from"]) for x in unused_corrections],
        ["Month-day", "Link", "Field", "Expected text"],
    )
    section(
        "Identical texts on the same day, merged into the first copy",
        [(a["date"], a["order"], a["name"], a["detail"]) for a in actions if a["action"] == "merged"],
        ["Date", "Site #", "Name", "Detail"],
    )

    section(
        "Missing tone lines",
        [(dt, h["order"], h["name"], _excerpt(h["text"])) for dt, h in hymns if not h["toneLine"]],
        ["Date", "#", "Name", "Text starts"],
    )

    section(
        "Tone lines not starting with \"Ἦχος\"",
        [(dt, h["order"], h["name"], h["toneLine"]) for dt, h in hymns
         if h["toneLine"] and not h["toneLine"].startswith("Ἦχος")],
        ["Date", "#", "Name", "Tone line"],
    )

    section(
        "Texts without any breathing mark (monotonic on the site)",
        [(dt, h["order"], h["name"], _excerpt(h["text"])) for dt, h in hymns
         if not _has_breathing(h["text"])],
        ["Date", "#", "Name", "Text starts"],
    )

    by_date = {d["date"]: d for d in days}
    missing_feasts = []
    for name, link, feast_date in feasts:
        day = by_date.get(feast_date.isoformat())
        if day is None:
            continue
        if not any(h["link"] == link for h in day["hymns"]):
            listed = "; ".join(h["name"] for h in day["hymns"]) or "(nothing)"
            missing_feasts.append((feast_date.isoformat(), name, link, listed))
    section(
        f"Major feasts without their own hymn (checked {len(feasts)} feasts from saint.gr's feast calendars)",
        missing_feasts,
        ["Date", "Feast", "Link", "Hymns listed that day"],
    )

    section(
        f"Suspiciously short texts (< {SHORT_TEXT_CHARS} chars)",
        [(dt, h["order"], h["name"], len(h["text"]), _excerpt(h["text"])) for dt, h in hymns
         if len(h["text"]) < SHORT_TEXT_CHARS],
        ["Date", "#", "Name", "Chars", "Text"],
    )

    by_text = defaultdict(list)
    for dt, h in hymns:
        by_text[h["text"]].append((dt, h["order"], h["name"]))
    same_day, across = [], []
    for text, uses in by_text.items():
        dates = [u[0] for u in uses]
        for dt in sorted(set(dates)):
            if dates.count(dt) > 1:
                same_day.append((dt, "; ".join(f"#{o} {n}" for d2, o, n in uses if d2 == dt), _excerpt(text)))
        if len(set(dates)) > 1:
            across.append((", ".join(f"{d} #{o} {n}" for d, o, n in uses), _excerpt(text)))
    names_same_day = []
    for d in days:
        names = Counter(h["name"] for h in d["hymns"])
        names_same_day += [(d["date"], n, c) for n, c in names.items() if c > 1]
    section("Duplicate texts on the same day", same_day, ["Date", "Hymns", "Text"])
    section("Duplicate names on the same day", names_same_day, ["Date", "Name", "Times"])
    section("Same text on more than one day", across, ["Where", "Text"])

    section(
        "Names not linking to a saint page (possible movable feasts)",
        [(dt, h["order"], h["name"], h["link"]) for dt, h in hymns if not SAINT_LINK.match(h["link"])],
        ["Date", "#", "Name", "Link"],
    )

    section(
        "Page / parser warnings",
        [(d["date"], wmsg) for d in days for wmsg in d["warnings"]],
        ["Date", "Warning"],
    )

    w("## Text hygiene\n")
    w("All fields were normalised to Unicode NFC. Whitespace inside a line was collapsed the way a "
      "browser renders HTML. Nothing else was edited except the lookalike fixes below.\n")
    nfc = Counter()
    for f in findings:
        if f["kind"] == "nfc":
            for part in f["detail"].split(", "):
                key, _, n = part.rpartition(" ×")
                nfc[key or part] += int(n) if n.isdigit() else 1
    section("NFC changes (code point → code point, total count)",
            sorted(nfc.items()), ["Change", "Count"])
    for kind, title in (
        ("lookalike-fixed", "Latin lookalikes fixed"),
        ("mixed-script-unfixed", "Mixed-script words NOT fixed (need review)"),
        ("non-greek-word", "Non-Greek words (not changed)"),
    ):
        section(title,
                [(f["date"], f["order"], f["field"], f["before"], f["after"], f["detail"])
                 for f in findings if f["kind"] == kind],
                ["Date", "#", "Field", "Before", "After", "Detail"])

    counts, where = _unusual_chars(days)
    section(
        "Characters outside Greek letters and common punctuation",
        [(repr(ch), f"U+{ord(ch):04X}", unicodedata.name(ch, "?"), n,
          ", ".join(sorted(where[ch])[:5]) + (" …" if len(where[ch]) > 5 else ""))
         for ch, n in counts.most_common()],
        ["Char", "Code", "Name", "Count", "Dates"],
    )
    return "\n".join(out) + "\n"
