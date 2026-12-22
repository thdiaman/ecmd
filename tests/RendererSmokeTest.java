import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.ecmd.plugin.preview.MarkdownRenderer;
import com.ecmd.plugin.preview.PreviewColors;
import com.ecmd.plugin.preview.UrlResolver;

/**
 * Headless checks of the Markdown renderer (no Eclipse needed). Run with run-renderer-test.bat / .sh, or:
 * <pre>java -cp classes;lib/* RendererSmokeTest.java [outputFolder] [markdownFile...]</pre>
 * With an output folder it also writes light and dark preview pages for the given Markdown files (and the sample).
 */
public class RendererSmokeTest {

	private static int failures;
	private static int checks;

	public static void main(String[] args) throws Exception {
		URI base = URI.create("file:///C:/proj/docs/");
		URI root = URI.create("file:///C:/proj/");
		UrlResolver resolver = new UrlResolver(base, root);

		// ---- inline formatting, symbols, code
		String html = body("As of **now** `RAW/` and *italic* ~~gone~~ \u2014 a \u2013 b > c & d\n\n> quote\n\n"
				+ "- one\n- two\n  - nested\n\n1. a\n2. b\n\n```java\nint x = 1 < 2;\n```\n", resolver);
		has(html, "<strong>now</strong>", "bold");
		has(html, "<code>RAW/</code>", "inline code");
		has(html, "<em>italic</em>", "italic");
		has(html, "<del>gone</del>", "strikethrough");
		has(html, "\u2014", "em dash kept");
		has(html, "\u2013", "en dash kept");
		has(html, "&gt; c &amp; d", "> and & escaped");
		has(html, "<blockquote>", "blockquote");
		has(html, "<ul>", "bullet list");
		has(html, "<ol>", "ordered list");
		has(html, "<pre><code class=\"language-java\">int x = 1 &lt; 2;", "fenced code escaped");

		// ---- tables
		String table = "| Workstream | Status / next action |\n|:---|:---:|\n| IoTO deployment | **Blocked:** DNS and TLS unresolved |\n"
				+ "| Pilot data | Waiting<br>on IoTO |\n";
		html = body(table, resolver);
		has(html, "<table>", "table");
		has(html, "<thead>", "table head");
		has(html, "<th", "table header cell");
		has(html, "<td", "table cell");
		has(html, "<strong>Blocked:</strong>", "bold in cell");
		has(html, "Waiting<br>on IoTO", "<br> kept in cell");
		java.util.regex.Matcher th = java.util.regex.Pattern.compile("<th[^>]*>").matcher(html);
		while (th.find()) {
			System.out.println("  (header cell markup: " + th.group() + ")");
		}

		// ---- headings and anchors
		html = body("# Title\n\n## Hello, World!\n\n## Hello, World!\n\n[jump](#hello-world)\n", resolver);
		has(html, "<h2 id=\"hello-world\">", "heading id");
		has(html, "<h2 id=\"hello-world-1\">", "duplicate heading id");
		has(html, "href=\"#hello-world\"", "fragment link kept");

		// ---- task list, autolink
		html = body("- [x] done\n- [ ] todo\n\nSee https://example.org/a?b=1&c=2 now\n", resolver);
		has(html, "type=\"checkbox\"", "task list");
		has(html, "href=\"https://example.org/a?b=1&amp;c=2\">https://example.org/a?b=1&amp;c=2</a>", "bare URL autolinked");

		// ---- relative resources
		html = body("![pic](<images/a b.png>) ![enc](images/c%20d.png)\n\n![rooted](/img/x.png)\n\n[doc](other.md#x) [up](../README.md)\n", resolver);
		has(html, "src=\"file:///C:/proj/docs/images/a%20b.png\"", "relative image resolved (space)");
		has(html, "src=\"file:///C:/proj/docs/images/c%20d.png\"", "relative image resolved (percent-encoded)");
		has(html, "src=\"file:///C:/proj/img/x.png\"", "root-relative image resolved against project");
		has(html, "href=\"file:///C:/proj/docs/other.md#x\"", "relative link resolved");
		has(html, "href=\"file:///C:/proj/README.md\"", "parent-folder link resolved");
		html = body("[ext](https://example.org) [mail](mailto:a@b.c)\n", resolver);
		has(html, "rel=\"noopener noreferrer\" href=\"https://example.org\"", "external link flagged");
		has(html, "href=\"mailto:a@b.c\"", "mailto kept");

		// ---- unsafe URLs
		html = body("[a](javascript:alert(1)) [b](java&#115;cript:alert(1)) [c](vbscript:x) [d](file:///C:/secret.txt) "
				+ "![e](C:\\secret.png) ![f](data:text/html;base64,AAAA) ![g](data:image/png;base64,AAAA)\n", resolver);
		lacks(html, "javascript", "javascript: link blocked");
		lacks(html, "vbscript", "vbscript: link blocked");
		lacks(html, "secret", "local absolute URLs blocked");
		lacks(html, "text/html", "data:text/html blocked");
		has(html, "data:image/png;base64,AAAA", "data:image allowed for images");

		// ---- raw HTML
		html = body("<script>alert(1)</script>\n\nbefore <img src=\"pic.png\" onerror=\"alert(1)\" width=\"40\"> "
				+ "<a href=\"javascript:alert(1)\" onclick=\"x()\">link</a> <iframe src=\"x\"></iframe> "
				+ "<span style=\"color:red\" id=\"i\">s</span> a < b\n\n<details open><summary>More</summary>\n\ninside\n\n</details>\n"
				+ "\n<!-- hidden -->\n", resolver);
		lacks(html, "<script", "script removed");
		lacks(html, "alert", "script content removed");
		lacks(html, "onerror", "event attributes removed");
		lacks(html, "onclick", "event attributes removed (a)");
		lacks(html, "<iframe", "iframe escaped");
		lacks(html, "style=", "style attribute removed");
		lacks(html, "hidden", "comment dropped");
		has(html, "<img src=\"file:///C:/proj/docs/pic.png\" width=\"40\">", "img kept with safe attributes");
		has(html, "<details open=\"\">", "details kept");
		has(html, "&lt;iframe", "iframe shown as text");

		// ---- not a local file: relative URLs are left alone
		html = MarkdownRenderer.renderBody("![x](a.png)", new UrlResolver(null, null));
		has(html, "src=\"a.png\"", "no base folder: relative URL unchanged");

		// ---- page
		String page = MarkdownRenderer.renderPage("# Hi", resolver, PreviewColors.lightTheme(), 15);
		has(page, "Content-Security-Policy", "CSP present");
		has(page, "default-src 'none'", "CSP blocks everything by default (scripts included)");
		has(page, "<meta charset=\"utf-8\">", "charset");
		has(page, "<main class=\"markdown-body\">", "document container");
		String dark = MarkdownRenderer.renderPage("# Hi", resolver, PreviewColors.darkTheme(), 15);
		has(dark, "color-scheme: dark", "dark page");
		has(page, "color-scheme: light", "light page");

		// ---- colours
		check(PreviewColors.of(0x2B2B2B, 0xDDDDDD).dark(), "dark editor background detected");
		check(!PreviewColors.of(0xFFFFFF, 0x000000).dark(), "light editor background detected");

		// ---- optional: write pages for looking at them
		if (args.length > 0) {
			Path out = Path.of(args[0]);
			Files.createDirectories(out);
			for (int i = 1; i < args.length; i++) {
				Path md = Path.of(args[i]).toAbsolutePath();
				String text = Files.readString(md, StandardCharsets.UTF_8);
				UrlResolver r = new UrlResolver(md.getParent().toUri(), md.getParent().toUri());
				String name = md.getFileName().toString().replaceAll("\\.[^.]+$", "");
				Files.writeString(out.resolve(name + "-light.html"),
						MarkdownRenderer.renderPage(text, r, PreviewColors.lightTheme(), 15), StandardCharsets.UTF_8);
				Files.writeString(out.resolve(name + "-dark.html"),
						MarkdownRenderer.renderPage(text, r, PreviewColors.darkTheme(), 15), StandardCharsets.UTF_8);
				System.out.println("wrote " + out.resolve(name + "-light.html") + " and -dark.html");
			}
		}

		System.out.println(checks + " checks, " + failures + " failed");
		if (failures > 0) {
			System.exit(1);
		}
	}

	private static String body(String markdown, UrlResolver resolver) {
		return MarkdownRenderer.renderBody(markdown, resolver);
	}

	private static void has(String html, String expected, String what) {
		boolean ok = html.contains(expected);
		check(ok, what);
		if (!ok) {
			System.out.println("      expected to contain: " + expected + "\n      actual: " + html.replace("\n", "\\n"));
		}
	}

	private static void lacks(String html, String unexpected, String what) {
		boolean ok = !html.contains(unexpected);
		check(ok, what);
		if (!ok) {
			System.out.println("      must not contain: " + unexpected + "\n      actual: " + html.replace("\n", "\\n"));
		}
	}

	private static void check(boolean ok, String what) {
		checks++;
		if (!ok) {
			failures++;
		}
		System.out.println((ok ? "  ok   " : "  FAIL ") + what);
	}
}
