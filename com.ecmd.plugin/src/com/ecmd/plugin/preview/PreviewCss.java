package com.ecmd.plugin.preview;

/** The style sheet of the preview page: a clean, GitHub-like document style. */
final class PreviewCss {

	private PreviewCss() {
	}

	static String build(PreviewColors c, int fontSize) {
		return """
				:root { color-scheme: %SCHEME%; }
				html { background: %BG%; }
				body { margin: 0; background: %BG%; color: %FG%; font-size: %SIZE%px; line-height: 1.6;
				  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "Noto Sans", Helvetica, Arial, sans-serif;
				  -webkit-text-size-adjust: 100%; text-rendering: optimizeLegibility; }
				.markdown-body { box-sizing: border-box; max-width: 980px; margin: 0 auto; padding: 28px 40px 64px;
				  overflow-wrap: break-word; }
				.markdown-body > :first-child { margin-top: 0 !important; }
				.markdown-body > :last-child { margin-bottom: 0 !important; }
				h1, h2, h3, h4, h5, h6 { margin: 1.6em 0 16px; font-weight: 700; line-height: 1.25; }
				h1 { font-size: 2em; padding-bottom: .3em; border-bottom: 1px solid %BORDER%; }
				h2 { font-size: 1.5em; padding-bottom: .3em; border-bottom: 1px solid %BORDER%; }
				h3 { font-size: 1.25em; }
				h4 { font-size: 1em; }
				h5 { font-size: .875em; }
				h6 { font-size: .85em; color: %MUTED%; }
				p, blockquote, ul, ol, dl, table, pre, details { margin: 0 0 16px; }
				a { color: %LINK%; text-decoration: none; }
				a:hover { text-decoration: underline; }
				strong, b { font-weight: 700; }
				ul, ol { padding-left: 2em; }
				ul ul, ul ol, ol ol, ol ul { margin-top: 0; margin-bottom: 0; }
				li + li { margin-top: .25em; }
				li > p { margin-top: 16px; }
				li input[type=checkbox] { margin: 0 .35em .2em -1.4em; vertical-align: middle; }
				li:has(> input[type=checkbox]) { list-style: none; }
				code, kbd, samp, tt { font-family: ui-monospace, SFMono-Regular, "Cascadia Mono", Consolas, "Liberation Mono",
				  Menlo, monospace; font-size: 85%; }
				:not(pre) > code { padding: .2em .45em; margin: 0; background: %CODEBG%; border-radius: 6px; }
				pre { padding: 16px; overflow: auto; line-height: 1.45; background: %CODEBG%; border-radius: 6px; }
				pre code { padding: 0; background: transparent; font-size: 88%; white-space: pre; }
				kbd { display: inline-block; padding: 2px 6px; line-height: 1; border: 1px solid %BORDER%;
				  border-bottom-width: 2px; border-radius: 6px; background: %HEADERBG%; }
				blockquote { padding: 0 1em; color: %MUTED%; border-left: .25em solid %QUOTE%; }
				blockquote > :first-child { margin-top: 0; }
				blockquote > :last-child { margin-bottom: 0; }
				hr { height: .2em; padding: 0; margin: 24px 0; background: %BORDER%; border: 0; border-radius: 2px; }
				img { max-width: 100%; height: auto; box-sizing: content-box; }
				del, s, strike { color: %MUTED%; }
				mark { background: %ACCENT%33; color: inherit; padding: 0 .2em; border-radius: 3px; }
				details summary { cursor: pointer; font-weight: 600; }
				table { border-collapse: collapse; border-spacing: 0; width: 100%; margin: 0 0 20px;
				  border: 1px solid %BORDER%; }
				th, td { padding: 8px 14px; border: 1px solid %BORDER%; vertical-align: top; overflow-wrap: break-word; }
				th { font-weight: 700; background: %HEADERBG%; }
				th:not([align]):not([style*="text-align"]), td:not([align]):not([style*="text-align"]) { text-align: left; }
				tbody tr:nth-child(even) td { background: %ZEBRA%; }
				"""
				.replace("%SCHEME%", c.dark() ? "dark" : "light").replace("%BG%", c.bg()).replace("%FG%", c.fg())
				.replace("%SIZE%", Integer.toString(Math.max(8, Math.min(40, fontSize)))).replace("%BORDER%", c.border())
				.replace("%MUTED%", c.muted()).replace("%LINK%", c.link()).replace("%CODEBG%", c.codeBg())
				.replace("%HEADERBG%", c.headerBg()).replace("%QUOTE%", c.quoteBorder()).replace("%ACCENT%", c.accent())
				.replace("%ZEBRA%", c.zebra());
	}
}
