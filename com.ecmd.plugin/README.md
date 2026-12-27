# EcMD – Markdown editor and preview for Eclipse

Bundle-SymbolicName: `com.ecmd.plugin`. Opens `*.md` / `*.markdown` in a multi-page editor with the tabs
**Markdown Source** and **Preview** along its bottom edge. See the [repository README](../README.md) for features,
install and release, and [TESTING.md](../TESTING.md) for build commands and the QA checklist.

## How it is built

| Class | Job |
|---|---|
| `editors.MarkdownEditor` | `MultiPageEditorPart`. Page 0 = source editor, page 1 = preview. Forces `SWT.BOTTOM` tabs (the stock class takes the position from a workbench preference). Is itself an `ITextEditor` that delegates to the source page (selection, document, `selectAndReveal`, ...), because tools such as the Claude Code plug-in check `part instanceof ITextEditor`. Also answers `getAdapter(ITextEditor.class)` with the source editor on both tabs, so tools that follow the current text editor (e.g. GitHub Copilot) keep working after the Preview was shown. Save and Save As go to the source page, the tab title follows the input |
| `editors.MarkdownSourceEditor` | `TextEditor` with a `ProjectionViewer` (folding), soft wrap, Markdown colouring, and the formatting helpers |
| `editors.MarkdownScanner`, `MarkdownPartitionScanner`, `MarkdownDocumentSetup` | Line-based Markdown colouring (preference *minimal*, the default: plain text, bold headings; or *colorful*); fenced code blocks are their own document partition (set up by the `documentSetup` extension) |
| `editors.MarkdownFolding` | Heading and fenced-code folds, refreshed 300 ms after edits |
| `editors.MarkdownEditorContributor` | Routes Edit menu, status line and toolbar items to the source page |
| `preview.PreviewPage` | SWT `Browser`; renders from the editor's `IDocument` (unsaved text included) whenever it is shown and 350 ms after edits while visible; intercepts every navigation |
| `preview.MarkdownRenderer` | commonmark-java (CommonMark, tables, strikethrough, task lists, autolinks) to a full HTML page with heading ids |
| `preview.UrlResolver`, `preview.HtmlFilter` | Relative URL to `file:` URI resolution; blocks `javascript:` and other schemes; allow-list for raw HTML |
| `preview.PreviewCss`, `preview.PreviewColors` | The page style, derived from the editor background and text colour (or fixed light/dark) |

The renderer package has no Eclipse dependencies and is tested by `../tests/RendererSmokeTest.java`.

## Safety of the preview

The page is loaded from a temporary file in the plug-in's state folder (`.metadata/.plugins/com.ecmd.plugin/preview/`,
removed when the editor closes). It carries `Content-Security-Policy: default-src 'none'; img-src file: http: https: data:;
style-src 'unsafe-inline'`, so no script can run even if raw HTML slips through the filter; raw HTML is also reduced to a fixed
set of tags and attributes. Remote images (`https:`) are loaded when the document references them.

## Bundled libraries (`lib/`)

See `lib/README.txt`. The jars are on `Bundle-ClassPath`, so the plug-in does not depend on which `org.commonmark`
bundle (if any) the Eclipse in use ships.
