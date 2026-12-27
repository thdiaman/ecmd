# Building, launching and testing EcMD

Paths below are the ones on the machine where EcMD was written (Windows, Eclipse SDK 4.39 with PDE in
`C:\Program Files\eclipsesdk`, JDK 25 in `C:\Program Files\Java\jdk-25.0.1`). Adjust them to yours.

## 1. Renderer test (no Eclipse needed)

Checks the Markdown to HTML part: inline formatting, tables, headings and anchors, task lists, autolinks, relative image
and link resolution, blocked `javascript:` / `file:` / `data:text/html` URLs, and the raw HTML filter (53 checks).

```
cd tests
run-renderer-test.bat                                   (Linux/macOS: sh run-renderer-test.sh)
run-renderer-test.bat out ..\samples\ecmd-demo\STATUS.md   also writes out\STATUS-light.html and -dark.html
```

Open the two HTML files in any browser to look at the page the Preview shows.

## 2. Build the update site (p2) from the command line

```
cd com.ecmd.updatesite\build
build-site.bat --eclipse-home "C:\Program Files\eclipsesdk"      (Linux/macOS: sh build-site.sh --eclipse-home /opt/eclipse)
```

Needs a JDK 17+ on the `PATH`, and an Eclipse that contains the p2 publisher (the Eclipse SDK 4.39 was used; other
packages were not tried). It compiles the plug-in against that Eclipse
(`--release 17`), packages plug-in and feature, publishes them, adds the category, and writes
`com.ecmd.updatesite/dist/ecmd-updatesite-<version>.zip`. Then install it into the Eclipse you work in:
Help > Install New Software… > Add… > Archive… > the zip > EcMD > Next… > restart.

## 3. Launch from source (needs PDE)

1. Import `com.ecmd.plugin` (File > Import > Existing Projects into Workspace > this repository folder).
2. Right-click `com.ecmd.plugin` > Run As > Eclipse Application.
3. In the new workbench: File > Import > General > Existing Projects into Workspace > `samples/ecmd-demo`; open `STATUS.md`.

If your running Eclipse has no PDE (check Help > About Eclipse IDE > Installation Details for "Plug-in Development
Environment"), install the "Eclipse SDK" or use step 2 and install the zip.

## 4. QA checklist

Use `samples/ecmd-demo` unless stated otherwise. Tick each box in a real workbench.

### Layout
- [ ] `STATUS.md` opens in "EcMD Markdown Editor"; two small tabs **Markdown Source** and **Preview** sit along the
      **bottom** edge of the editor, **Markdown Source** is active.
- [ ] The tab titles and the editor tab show `STATUS.md`; no extra perspective, view or project nature was added.

### Markdown Source
- [ ] Line numbers, monospace font, current-line highlight, soft wrapping (toggle with Alt+Shift+Y).
- [ ] Default colouring is minimal: all text in the normal editor colour, only `#` heading lines bold.
- [ ] Preferences > EcMD > Markdown source colouring > Colourful: at once headings, `**bold**`, `*italic*`, `` `code` ``,
      links, `>` quotes, list markers, table pipes and the `|---|---|` row and fenced code blocks get colours; back to
      Minimal removes them. Check both in the light and the dark theme.
- [ ] Folding markers appear next to headings and fenced blocks; collapsing keeps the heading line visible.
- [ ] Type, undo (Ctrl+Z), redo (Ctrl+Y): they work; the editor tab shows `*` / the dirty dot after typing.
- [ ] Edit > Undo/Redo/Cut/Copy/Paste/Find-Replace are enabled in the Source tab and disabled-or-harmless in Preview.
- [ ] Right-click > **EcMD** submenu; `Ctrl+B`, `Ctrl+I`, `Ctrl+Shift+C` wrap the selection (or place the caret inside).

### Preview: content
- [ ] Switch to **Preview** (mouse, or `Ctrl+Shift+V`): readable document style, large bold headings, comfortable margins.
- [ ] Bold, italic, strikethrough, inline code (subtle pill), nested bullet lists, numbered lists, task-list check boxes.
- [ ] `—`, `–`, `→`, `≤`, `é`, Greek text render correctly; a lone `>` and `&` appear as characters.
- [ ] Both **tables** are real tables: borders, shaded bold header row, zebra rows, padding; long cells wrap and do not
      squeeze other columns; `:---:` and `---:` align centre/right; resize the editor narrower and the table still fits.
- [ ] Blockquote, fenced code block (monospace, shaded, no wrapping, scrolls horizontally), horizontal rule.

### Preview: unsaved edits and editor lifecycle
- [ ] Type a new paragraph in Source **without saving**, switch to Preview: the new text is there immediately.
- [ ] Stay in Preview, then change the file from outside (edit and save it in another program, then accept Eclipse's
      "file changed" reload prompt): the Preview refreshes within about a second.
- [ ] Scroll the Preview down, change the text in another editor, come back: the scroll position is kept.
- [ ] **Save** (Ctrl+S) from the Source tab clears the dirty marker. Try Ctrl+S while the Preview tab has the focus.
      (Known risk: some embedded browsers swallow Ctrl+S; if so, click into the Source tab or use File > Save.)
- [ ] **Save As…** to `copy.md` in the project: the editor tab is renamed to `copy.md`, the Preview now shows the copy
      (not the old file), and relative images still load.
- [ ] Close the editor and reopen it, close all editors, open two Markdown files side by side: no stale preview, no
      errors in Window > Show View > Error Log.
- [ ] Open a Markdown file from outside the workspace (File > Open File…): it opens and previews; relative images next to it load.

### Links and images
- [ ] The sample image (`images/architecture.svg`) shows in the Preview; a missing image shows the browser's broken-image icon.
- [ ] Click the relative link "relative link to the notes": `docs/notes.md` opens in a **new Eclipse editor**; the Preview
      itself is not replaced. In `notes.md` click "status page" to go back, and "to the end" to scroll inside the page.
- [ ] Click an `https://` link (e.g. commonmark.org) and the bare URL: your **system browser** opens; the Preview stays.
- [ ] Ctrl+click and middle-click on a link also leave the Preview alone.
- [ ] `docs/notes.md`: the `<script>` line shows nothing and no alert appears; the `<details>` block expands.
- [ ] Add `[x](javascript:alert(1))` to a file: clicking it does nothing.

### Themes
- [ ] Light Eclipse theme: white page, dark text, blue links.
- [ ] Dark Eclipse theme (Preferences > General > Appearance > Theme: Dark, restart): the Source colours switch to the dark
      palette, the Preview becomes dark with readable text, borders, table header and inline code; no white flash that stays.
- [ ] Preferences > EcMD > "Preview colours": Always light / Always dark override the theme; font size changes the text.

### Robustness
- [ ] With the **Claude Code** Eclipse plug-in connected: open `STATUS.md` (EcMD), select a few words in the Source tab and ask
      Claude which file is open and what is selected; it must name the file, the lines and the text. Asking Claude to open
      the file at a line must switch the editor to the Markdown Source tab and select that line.
- [ ] With the **GitHub Copilot** plug-in signed in: in the Markdown Source tab a grey suggestion appears while typing and
      **Tab accepts it**. Repeat after this sequence: switch to Preview, click another editor, click the Markdown editor
      again (Preview still showing), click the Markdown Source tab and type: Tab must still accept.
- [ ] With Window > Preferences > General > Editors > File Associations set to another editor for `*.md`, Open With >
      EcMD Markdown Editor still works.
- [ ] (Optional) On a machine without WebView2 / WebKitGTK the Preview tab shows an explanation and a button to open the
      page in the system browser instead of failing.

## 5. What has and has not been verified

Verified by running the packaged plug-in in a scratch copy of Eclipse SDK 4.39 (Windows 10, WebView2 159) with a test bundle
that drives the workbench (34 checks, `failures=0`, no errors or key-binding conflicts in the workspace log):
default editor for `*.md`; bottom tabs and their titles; minimal source colouring by default (bold headings only), live
switching to and from the colour scheme, fenced-code partition, folding annotations, word wrap; dirty state; Preview shows unsaved text; HTML table, relative image loaded (naturalWidth 560) under the
content security policy; clicking a relative `.md` link opens it in Eclipse; light, dark and auto-follow-editor themes; Bold
command through the command service; `Ctrl+Shift+V` binding resolves; Save clears the dirty state and writes the file;
the title and Preview follow a changed input (the mechanism behind Save As); no temp files after closing; reopening works.

The Tab behaviour with GitHub Copilot was checked with a stand-in: a Tab key binding in the same scope as Copilot's, and a
listener that follows the active editor the way Copilot's `EditorLifecycleListener` does (read from its bytecode). Before the
fix the stand-in kept pointing at the previously active editor after the Preview sequence above; after the fix it follows
the Markdown source editor. The real Copilot plug-in was not run (it needs a signed-in account).

The Claude Code plug-in's selection tracking, "current selection" and "open file at line" were checked the same way, with code that
mirrors the checks read from its bytecode (`part instanceof ITextEditor`, then an `ITextSelection`). Before the change the
editor was not recognised at all (confirmed live against the real plug-in as well); after it, the file, lines and text are seen.

**Not verified** (tick these in the checklist above): the Save As dialog itself; real keyboard shortcut presses (only the
binding lookup and the command service were exercised); Ctrl+S while the browser has the focus; clicking an external link
(it would open your browser); Ctrl+click / middle-click handling; scroll-position restore after a refresh; a real dark
Eclipse theme (the editor colour preferences were changed instead); installing from the generated update site into
another Eclipse; Eclipse versions other than 4.39; Linux and macOS; a machine without a browser backend.
