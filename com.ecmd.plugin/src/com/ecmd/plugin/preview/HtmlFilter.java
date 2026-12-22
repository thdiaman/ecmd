package com.ecmd.plugin.preview;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keeps raw HTML in a Markdown document (such as {@code <br>} in table cells or {@code <details>}) but only the
 * harmless part: a fixed list of tags and attributes. Everything else is shown as text. Scripts are blocked
 * a second time by the Content-Security-Policy of the page.
 */
public final class HtmlFilter {

	private HtmlFilter() {
	}

	private static final Set<String> TAGS = Set.of("a", "abbr", "b", "blockquote", "br", "caption", "center", "cite",
			"code", "dd", "del", "details", "div", "dl", "dt", "em", "h1", "h2", "h3", "h4", "h5", "h6", "hr", "i", "img",
			"ins", "kbd", "li", "mark", "ol", "p", "pre", "q", "s", "samp", "small", "span", "strike", "strong", "sub",
			"summary", "sup", "table", "tbody", "td", "tfoot", "th", "thead", "tr", "tt", "u", "ul", "var");
	private static final Set<String> VOID = Set.of("br", "hr", "img");

	private static final Pattern DROP = Pattern.compile(
			"<(script|style|iframe|object|embed|noscript|template|textarea)\\b.*?</\\1\\s*>",
			Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
	private static final Pattern TOKEN = Pattern.compile("<!--.*?-->|<(/?)([a-zA-Z][a-zA-Z0-9-]*)"
			+ "((?:\\s+[^\\s\"'<>/=]+(?:\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s\"'=<>`]+))?)*)\\s*(/?)>", Pattern.DOTALL);
	private static final Pattern ATTR = Pattern
			.compile("([^\\s\"'<>/=]+)(?:\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'=<>`]+)))?");
	private static final Pattern SIZE = Pattern.compile("\\d{1,4}(%|px)?");
	private static final Pattern SMALL_INT = Pattern.compile("\\d{1,6}");

	public static String filter(String html, UrlResolver resolver) {
		String source = DROP.matcher(html).replaceAll("");
		StringBuilder out = new StringBuilder(source.length());
		Matcher m = TOKEN.matcher(source);
		int last = 0;
		while (m.find()) {
			appendText(out, source.substring(last, m.start()));
			last = m.end();
			String all = m.group();
			if (all.startsWith("<!--")) {
				continue; // comments are dropped
			}
			boolean closing = !m.group(1).isEmpty();
			String name = m.group(2).toLowerCase(Locale.ROOT);
			if (!TAGS.contains(name)) {
				out.append(escape(all));
				continue;
			}
			if (closing) {
				if (!VOID.contains(name)) {
					out.append("</").append(name).append('>');
				}
				continue;
			}
			out.append('<').append(name);
			Matcher a = ATTR.matcher(m.group(3));
			while (a.find()) {
				String attribute = a.group(1).toLowerCase(Locale.ROOT);
				String value = a.group(2) != null ? a.group(2) : a.group(3) != null ? a.group(3) : a.group(4);
				String clean = cleanAttribute(name, attribute, value == null ? "" : value, resolver);
				if (clean != null) {
					out.append(' ').append(attribute).append("=\"").append(clean).append('"');
				}
			}
			out.append('>');
		}
		appendText(out, source.substring(last));
		return out.toString();
	}

	private static String cleanAttribute(String tag, String name, String value, UrlResolver resolver) {
		switch (name) {
		case "title":
		case "lang":
			return escapeAttribute(value);
		case "dir":
			return value.equals("ltr") || value.equals("rtl") ? value : null;
		case "align":
			return value.matches("(?i)left|right|center|justify") ? value.toLowerCase(Locale.ROOT) : null;
		case "valign":
			return value.matches("(?i)top|middle|bottom|baseline") ? value.toLowerCase(Locale.ROOT) : null;
		default:
			break;
		}
		switch (tag + ":" + name) {
		case "a:href": {
			String url = resolver.resolve(value, UrlResolver.Kind.LINK);
			return url.isEmpty() ? null : escapeAttribute(url);
		}
		case "img:src": {
			String url = resolver.resolve(value, UrlResolver.Kind.IMAGE);
			return url.isEmpty() ? null : escapeAttribute(url);
		}
		case "img:alt":
			return escapeAttribute(value);
		case "img:width":
		case "img:height":
			return SIZE.matcher(value).matches() ? value : null;
		case "td:colspan":
		case "td:rowspan":
		case "th:colspan":
		case "th:rowspan":
		case "ol:start":
			return SMALL_INT.matcher(value).matches() ? value : null;
		case "details:open":
			return "";
		default:
			return null;
		}
	}

	private static void appendText(StringBuilder out, String text) {
		out.append(text.replace("<", "&lt;"));
	}

	private static String escape(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	private static String escapeAttribute(String text) {
		return text.replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;");
	}
}
