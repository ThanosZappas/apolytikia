# Απολυτίκια

Personal, offline Android app (Kotlin, Jetpack Compose, Room, Glance widget) that shows the
apolytikion of the liturgical day in polytonic Greek. The hymn data is scraped from saint.gr by the
Python scraper in `scraper/` into `data/<year>.json`; see README.md and scraper/README.md.

<!-- workbench rules v2: kept by `wb integrate`; run it again to update. Project notes go outside these markers. -->
## Open work lives on the workbench

Kostas tracks every project on one local board, the workbench (`wb open` → http://localhost:4321). This project is `apolytikia` there. Open work goes on the board, never in a markdown list: tasks, bugs, ideas, and everything that waits on Kostas. Use the `wb` command, or the workbench MCP server's tools when you have them (named in brackets).

- **A prompt that names an item** (`wb-` and four letters or digits) means reading it first: `wb show <ref>` (get_item). Its body, notes and pictures are the brief. When Kostas answers a decision or reports a result, record it on the item word for word (`wb note`, add_note) before acting on it.
- **Your work, while you do it:** `wb start <ref> --branch <branch>` when you begin (start_item), or `wb add "…"` first when there's no item yet (add_item). `wb done <ref> "<branch or commit>: what changed"` when it lands (finish_item), `wb wait <ref> "why"` when you're blocked (wait_item).
- **Everything you leave for Kostas is its own item** with the right kind: `decision` (the options, what each changes, your recommendation), `check` (where to go, numbered steps, what right and wrong look like), `review` (the exact words or a picture), `setup` (each click, what to copy back). Kostas reads the board on a phone without opening the repo, so an item makes sense by itself: the content in the body, plain words, no pointers like "see docs/x.md" and no internal codes. Read `wb guide` before filing your first one.
- **Anything on screen gets a screenshot** on its item: `wb image add <ref> shot.png "what to look at"` (attach_image). Keep the file out of the repo.
- **Item refs** go in commit messages and PR titles (the ref in brackets at the end of the title), which links them to the item on the board. They never go into code or committed docs (this block names none), and an item is never `#12` (that's a pull request).
- **No `wb` and no MCP server** (a cloud session, CI)? End your report with a "For the workbench" list of what to add, start, finish or ask, and Kostas files it.
<!-- /workbench rules -->
