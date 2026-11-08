"""Text hygiene: NFC normalisation and Latin/Greek lookalike detection.

Only unambiguous lookalikes are fixed: a Latin letter that can only stand for one
Greek letter, inside a word that also contains Greek letters.
Everything else is reported, never changed.
"""
import unicodedata
from collections import Counter

# Latin letter -> the single Greek letter it stands for inside a Greek word.
# v, u and i were added after reviewing the 2026 data (decided 2026-11-05);
# a dotted Latin i stands for ί (iota with tonos).
LOOKALIKES = {
    "A": "Α", "B": "Β", "E": "Ε", "Z": "Ζ", "H": "Η", "I": "Ι", "K": "Κ",
    "M": "Μ", "N": "Ν", "O": "Ο", "P": "Ρ", "T": "Τ", "X": "Χ", "Y": "Υ",
    "o": "ο", "v": "ν", "u": "υ", "i": "ί",
}


def script_of(ch):
    if not unicodedata.category(ch).startswith("L"):
        return None
    name = unicodedata.name(ch, "")
    for script in ("GREEK", "LATIN", "CYRILLIC"):
        if name.startswith(script):
            return script.capitalize()
    return "Other"


def iter_words(s):
    """Yield (start, end) of runs of letters and combining marks."""
    i, n = 0, len(s)
    while i < n:
        if unicodedata.category(s[i])[0] in "LM":
            j = i
            while j < n and unicodedata.category(s[j])[0] in "LM":
                j += 1
            yield i, j
            i = j
        else:
            i += 1


def codepoints(s):
    return " ".join(f"U+{ord(c):04X}" for c in s)


def fix_lookalikes(word):
    """Return the word with Latin lookalikes replaced, or None if not fixable."""
    decomposed = unicodedata.normalize("NFD", word)
    out = []
    for i, ch in enumerate(decomposed):
        if script_of(ch) == "Latin":
            if ch not in LOOKALIKES:
                return None
            greek = LOOKALIKES[ch]
            followed_by_mark = i + 1 < len(decomposed) and unicodedata.combining(decomposed[i + 1])
            if followed_by_mark:
                # Keep the marks the source already has rather than adding a tonos.
                greek = unicodedata.normalize("NFD", greek)[0]
            out.append(greek)
        else:
            out.append(ch)
    return unicodedata.normalize("NFC", "".join(out))


def nfc_summary(before):
    """Count per-character NFC changes, e.g. {'U+1F71→U+03AC': 3}."""
    counts = Counter()
    for ch in before:
        after = unicodedata.normalize("NFC", ch)
        if after != ch:
            counts[f"U+{ord(ch):04X}→{codepoints(after)}"] += 1
    return counts


def clean(value):
    """Return (cleaned value, list of change/finding dicts)."""
    findings = []
    text = unicodedata.normalize("NFC", value)
    if text != value:
        summary = nfc_summary(value)
        detail = ", ".join(f"{k} ×{v}" for k, v in sorted(summary.items())) or "composed sequences"
        findings.append({"kind": "nfc", "before": "", "after": "", "detail": detail, "changed": True})

    pieces, last = [], 0
    for start, end in iter_words(text):
        word = text[start:end]
        scripts = {script_of(c) for c in word} - {None}
        if len(scripts) > 1:
            fixed = fix_lookalikes(word) if scripts == {"Greek", "Latin"} else None
            if fixed is not None:
                pieces.append(text[last:start])
                pieces.append(fixed)
                last = end
                findings.append({
                    "kind": "lookalike-fixed", "before": word, "after": fixed,
                    "detail": f"{codepoints(word)} → {codepoints(fixed)}", "changed": True,
                })
            else:
                findings.append({
                    "kind": "mixed-script-unfixed", "before": word, "after": word,
                    "detail": f"scripts {sorted(scripts)}: {codepoints(word)}", "changed": False,
                })
        elif scripts and scripts != {"Greek"}:
            findings.append({
                "kind": "non-greek-word", "before": word, "after": word,
                "detail": f"script {sorted(scripts)[0]}", "changed": False,
            })
    pieces.append(text[last:])
    return "".join(pieces), findings
