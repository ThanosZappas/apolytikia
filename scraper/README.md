# saint.gr scraper

Builds `data/<year>.json` (bundled into the app) plus a validation report. Python 3,
standard library only. Not part of the Android build.

```bash
python3 -I scraper/build.py --year 2026            # fetch missing pages, then build
python3 -I scraper/build.py --year 2026 --offline  # rebuild from the cache only
python3 -I -m unittest discover -s scraper/tests -t scraper
```

## Source

- Day page: `https://www.saint.gr/MM/DD/index.aspx`. The URL has no year: the site only
  serves the year it is currently on. Before January the next year is not reachable, so
  run the scraper for a year once saint.gr has rolled over to it. Every page's date is
  checked; a page for the wrong year stops the run and is not cached.
- Hymns come from the "Ακούσματα ημέρας" box, one `LiturgicalTextsIDn` block per hymn,
  in page order (`order` 0 is the main hymn). Only hymns with a recording on the site's
  YouTube channel appear there, and movable hymns of that year are included as listed.

## Politeness

Strictly sequential, 1–2 s random delay between requests, descriptive User-Agent, up to
3 retries with back-off. Raw HTML is cached in `data/cache/<year>/MM-DD.html` (not
committed), so re-runs make no requests.

## Outputs

- `data/<year>.json`: `{schemaVersion, year, source, generatedAt, days: [{date, month, day,
  hymns: [{order, name, toneLine, text, link}]}]}`. `text` uses `\n` for line breaks and
  `\n\n` between paragraphs. `toneLine` is `""` when the first line is not a tone line.
  `feasts: [{month, day, name}]` lists the year's great feasts (incl. movable ones) from saint.gr's
  feast calendars; the app marks them with a cross.
- `data/reports/<year>.md`: days with no hymns, missing tone lines, short texts,
  duplicates, non-saint links, parser warnings, and text-hygiene findings.
- `data/reports/<year>-hygiene.tsv`: every NFC change, lookalike fix and finding.

## Text hygiene

Text is normalised to NFC (which also maps oxia accents to their canonically equivalent
tonos code points) and whitespace is collapsed as a browser would. A Latin letter is
replaced only when it sits in a Greek word and can only stand for one Greek letter
(`A B E Z H I K M N O P T X Y o v u` → `Α Β Ε Ζ Η Ι Κ Μ Ν Ο Ρ Τ Χ Υ ο ν υ`, and a dotted
`i` → `ί`). Everything else is reported, never changed.


## Clean-up after parsing

- `exclusions.json`: hymns the site lists under the wrong saint, removed by
  month-day + saint link + start of text. A rule that matches nothing is reported, so it
  is easy to see when the site has fixed one.
- Identical texts on the same day (a joint hymn listed once per saint) are merged into
  the first copy, with the names joined by ` · `.
- `order` is renumbered from 0 afterwards. Both steps are listed in the report.
