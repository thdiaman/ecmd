# Project Atlas — status

As of 2026-12-16, based on `RAW` documents and meeting notes (latest: 2026-12-15). Statuses are reported, not
live-verified; planned dates do not confirm completion.

**Current structure**

- Local: `RAW/` contains four meeting transcripts (November–December 2026), the scope summary (DOCX/PDF), training
  checklists for TU2–TU4, and reference links. `.project` and `.settings/` hold Eclipse metadata; no implementation
  code is present here.
- Ecosystem: Data Hub + Data Cubes + Observatory (deployment, API, dashboard, Python SDK), feeding edge, application
  logic and GUI components. Application generation uses *Edge*, *Logic* and *View* (GUI).

**Tasks and statuses**

| Workstream | Reported status / next action |
|---|---|
| Observatory deployment / T2.3 | **Blocked:** public VM access, DNS and TLS unresolved. The partner targets its work by 18 Dec; infrastructure remains a dependency. |
| Pilot data / WP4 support | **Waiting on Observatory:** harmonise schemas/units, resume ingestion, upload historical data and test retrieval. |
| Generation engine / T2.4 | **Partial:** the SDK exists; *Edge* reported working; *Logic* supports the Observatory only; *View* needs work. SDK access was requested; receipt unconfirmed. |
| Data Cube GUI / T5.5 | **Planning:** obtain notebooks, endpoints and use cases; resolve access and prepare dashboard mock-ups. |

## Formatting tour

Plain text with **bold**, *italic*, ***both***, ~~strikethrough~~, `inline code`, and a [relative link to the notes](docs/notes.md).
Symbols and arrows: a > b, 5 – 10, em dash —, → ← ⇒, ≤ ≥ ≠, café, naïve, Ελληνικά.

> A blockquote with a second line,
> and **bold** inside it.

1. Ordered lists
2. keep their numbers
   - and nest bullet lists
   - without trouble

- [x] Task lists render check boxes
- [ ] unfinished items stay open

Alignment follows the delimiter row:

| Left | Center | Right |
|:-----|:------:|------:|
| a    |   b    |     1 |
| long text that needs to wrap inside its cell without squeezing the other columns | centered | 1,234 |

```java
// Fenced code keeps its formatting; < and & are escaped.
for (int i = 0; i < 3 && ready; i++) {
    System.out.println("Hello, " + i);
}
```

---

## Images and links

A relative image (resolved next to this file):

![Architecture sketch](images/architecture.svg)

An external link ([commonmark.org](https://commonmark.org)) opens in your system browser, a bare URL such as
https://github.github.com/gfm/ does too.
