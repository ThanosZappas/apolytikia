"""Parse one saint.gr day page (/MM/DD/index.aspx) into its hymns.

The hymns live in the "Ακούσματα ημέρας" box: one <div id="LiturgicalTextsIDn"
class="LiturgicalTexts"> per hymn, in page order. In each block the first <a> is
the saint/feast name, and the "w3-justify" div holds the text: first line is the
tone line, the rest is the hymn, followed by an mp3 download link.
"""
import re
import unicodedata
from dataclasses import dataclass, field
from datetime import date

from html_tree import Node, parse_html

MONTHS_GENITIVE = [
    "ιανουαριου", "φεβρουαριου", "μαρτιου", "απριλιου", "μαιου", "ιουνιου",
    "ιουλιου", "αυγουστου", "σεπτεμβριου", "οκτωβριου", "νοεμβριου", "δεκεμβριου",
]

_BLOCK_ID = re.compile(r"^LiturgicalTextsID(\d+)$")
_DATE_IN_TEXT = re.compile(r"(\d{1,2}) ([^\W\d_]+) (\d{4})")
_WHITESPACE = re.compile(r"\s+")


@dataclass
class RawHymn:
    order: int
    name: str
    link: str
    tone_line: str  # "" when the first line is not a tone line
    text: str
    notes: list = field(default_factory=list)


@dataclass
class ParsedDay:
    media_date: date | None  # header of the "Ακούσματα ημέρας" box
    feast_date: date | None  # heading "Στις D <month> YYYY εορτάζουν:"
    hymns: list
    warnings: list


def fold(s):
    """Lowercase and strip diacritics, for matching only (never for output)."""
    decomposed = unicodedata.normalize("NFD", s)
    return "".join(c for c in decomposed if not unicodedata.combining(c)).lower()


def parse_greek_date(s):
    """Find 'D <genitive month> YYYY' in s, e.g. 'Πέμπτη, 05 Νοεμβρίου 2026'."""
    m = _DATE_IN_TEXT.search(fold(s))
    if not m:
        return None
    day, month_name, year = m.groups()
    if month_name not in MONTHS_GENITIVE:
        return None
    try:
        return date(int(year), MONTHS_GENITIVE.index(month_name) + 1, int(day))
    except ValueError:
        return None


def is_tone_line(line):
    # Tolerates stray leading punctuation, e.g. "'Ηχος α'." with an apostrophe for the breathing.
    return fold(line).lstrip("'’‘`´΄ ").startswith("ηχος")


def is_media_link(href, text):
    href = (href or "").lower()
    return (
        "soundcloud.com" in href
        or "youtube.com" in href
        or href.endswith(".mp3")
        or "mp3" in fold(text)
    )


def _collect(node, out, notes):
    """Flatten node's content to text; <br> becomes '\n'."""
    for child in node.children:
        if isinstance(child, str):
            out.append(child)
        elif child.tag == "br":
            out.append("\n")
        elif child.tag in ("script", "style", "img"):
            continue
        elif child.tag == "a":
            if is_media_link(child.attrs.get("href"), child.text()):
                continue
            notes.append(f"link inside text kept as plain text: {child.attrs.get('href')}")
            _collect(child, out, notes)
        elif child.tag in ("div", "p"):
            out.append("\n")
            _collect(child, out, notes)
            out.append("\n")
        else:
            _collect(child, out, notes)


def _paragraphs(raw):
    """Split on blank lines; whitespace inside a line collapses as HTML renders it."""
    paragraphs, current = [], []
    for line in raw.split("\n"):
        line = _WHITESPACE.sub(" ", line).strip()
        if line:
            current.append(line)
        elif current:
            paragraphs.append(current)
            current = []
    if current:
        paragraphs.append(current)
    return paragraphs


def _parse_block(block, order, warnings):
    notes = []
    anchors = [c for c in block.element_children() if c.tag == "a"]
    if anchors:
        name = _WHITESPACE.sub(" ", anchors[0].text()).strip()
        link = anchors[0].attrs.get("href") or ""
    else:
        name, link = "", ""
        warnings.append(f"block {order}: no name link")

    content = next((n for n in block.iter() if n.tag == "div" and "w3-justify" in n.classes), None)
    if content is None:
        warnings.append(f"block {order} ({name}): no text container")
        return RawHymn(order, name, link, "", "", notes)

    raw = []
    _collect(content, raw, notes)
    paragraphs = _paragraphs("".join(raw))

    tone_line = ""
    if paragraphs and is_tone_line(paragraphs[0][0]):
        tone_line = paragraphs[0][0]
        rest = paragraphs[0][1:]
        paragraphs = ([rest] if rest else []) + paragraphs[1:]
    text = "\n\n".join("\n".join(p) for p in paragraphs)
    return RawHymn(order, name, link, tone_line, text, notes)


def _media_date(root):
    media = next((n for n in root.iter() if n.attrs.get("id") == "Media"), None)
    if media is None or media.parent is None:
        return None
    before = []
    for child in media.parent.children:
        if child is media:
            break
        if isinstance(child, str):
            before.append(child)
    return parse_greek_date(" ".join(before))


def _feast_date(root):
    for node in root.iter():
        if node.tag in ("h1", "h2", "h3"):
            heading = fold(node.text())
            if "εορταζουν" in heading:
                return parse_greek_date(node.text())
    return None


_NUMERIC_DATE = re.compile(r"^(\d{2})/(\d{2})/(\d{4})$")


def parse_feast_calendar(html):
    """Rows of a feast list page (e.g. /calendardodekaorto.aspx): [(name, link, date)]."""
    rows = []
    for tr in (n for n in parse_html(html).iter() if n.tag == "tr"):
        cells = [c for c in tr.element_children() if c.tag == "td"]
        if len(cells) < 2:
            continue
        link = next((a.attrs.get("href") or "" for a in cells[0].iter() if a.tag == "a"), "")
        m = _NUMERIC_DATE.match(cells[1].text().strip())
        if link and m:
            day, month, year = map(int, m.groups())
            rows.append((_WHITESPACE.sub(" ", cells[0].text()).strip(), link, date(year, month, day)))
    return rows


def parse_day(html):
    root = parse_html(html)
    warnings = []
    blocks = []
    for node in root.iter():
        if node.tag == "div":
            m = _BLOCK_ID.match(node.attrs.get("id") or "")
            if m and "LiturgicalTexts" in node.classes:
                blocks.append((int(m.group(1)), node))

    ids = [i for i, _ in blocks]
    if ids != list(range(len(ids))):
        warnings.append(f"block ids not sequential: {ids}")

    hymns = [_parse_block(node, order, warnings) for order, (_, node) in enumerate(blocks)]
    return ParsedDay(_media_date(root), _feast_date(root), hymns, warnings)
