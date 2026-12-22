package com.ecmd.plugin.preview;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Decides which URLs of a Markdown document may appear in the preview and turns relative ones into absolute
 * {@code file:} URIs next to the document. Contains no Eclipse code, so it can be tested on its own.
 */
public final class UrlResolver {

	/** What the URL is used for: links may be mailto:, images may be data:image/. */
	public enum Kind {
		LINK, IMAGE
	}

	private static final Pattern SCHEME = Pattern.compile("^([a-zA-Z][a-zA-Z0-9+.\\-]*):");
	private static final Pattern ENTITY = Pattern
			.compile("&#[xX]([0-9a-fA-F]{1,6});?|&#([0-9]{1,7});?|&(colon|Tab|NewLine|nbsp);", Pattern.CASE_INSENSITIVE);

	private final URI baseDir;
	private final URI rootDir;

	/**
	 * @param baseDir the folder of the document, or null if it is not a local file (relative URLs are then left
	 *                alone)
	 * @param rootDir what a URL starting with "/" refers to (the project folder), or null for the document folder
	 */
	public UrlResolver(URI baseDir, URI rootDir) {
		this.baseDir = directory(baseDir);
		this.rootDir = rootDir == null ? this.baseDir : directory(rootDir);
	}

	public URI getBaseDir() {
		return baseDir;
	}

	private static URI directory(URI uri) {
		if (uri == null) {
			return null;
		}
		String text = uri.toString();
		return text.endsWith("/") ? uri : URI.create(text + "/");
	}

	/** True for URLs that leave the document (http, https, mailto). */
	public static boolean isExternal(String url) {
		Matcher m = SCHEME.matcher(normalizeForCheck(url));
		if (!m.find()) {
			return false;
		}
		String scheme = m.group(1).toLowerCase(Locale.ROOT);
		return scheme.equals("http") || scheme.equals("https") || scheme.equals("mailto");
	}

	/**
	 * Returns the URL to put into the page, or "" if it must not be used (scripts, local files given as absolute
	 * URLs, unknown schemes).
	 */
	public String resolve(String url, Kind kind) {
		if (url == null || url.isBlank()) {
			return "";
		}
		url = url.strip();
		String probe = normalizeForCheck(url);
		if (probe.startsWith("#")) {
			return url;
		}
		Matcher m = SCHEME.matcher(probe);
		if (m.find()) {
			String scheme = m.group(1).toLowerCase(Locale.ROOT);
			if (scheme.equals("http") || scheme.equals("https")) {
				return url;
			}
			if (scheme.equals("mailto") && kind == Kind.LINK) {
				return url;
			}
			if (scheme.equals("data") && kind == Kind.IMAGE && probe.toLowerCase(Locale.ROOT).startsWith("data:image/")) {
				return url;
			}
			return "";
		}
		if (probe.startsWith("//")) {
			return "https:" + url;
		}
		if (baseDir == null) {
			return url;
		}
		String relative = url.replace('\\', '/');
		URI base = baseDir;
		if (probe.startsWith("/") || probe.startsWith("\\")) {
			base = rootDir;
			int i = 0;
			while (i < relative.length() && relative.charAt(i) == '/') {
				i++;
			}
			relative = relative.substring(i);
		}
		try {
			return fileUri(base.resolve(URI.create(encodeIllegal(relative))));
		} catch (IllegalArgumentException e) {
			return "";
		}
	}

	/** Writes file:/C:/x as file:///C:/x, which every browser engine accepts. */
	static String fileUri(URI uri) {
		String text = uri.toString();
		if (text.startsWith("file:/") && !text.startsWith("file://")) {
			return "file://" + text.substring("file:".length());
		}
		return text;
	}

	/** Percent-encodes characters that are not allowed in a URI (spaces, non-ASCII, ...), keeping existing escapes. */
	static String encodeIllegal(String text) {
		StringBuilder out = new StringBuilder(text.length() + 16);
		for (byte b : text.getBytes(StandardCharsets.UTF_8)) {
			int c = b & 0xff;
			if (c < 0x80 && (Character.isLetterOrDigit(c) || "-._~:/?#[]@!$&'()*+,;=%".indexOf(c) >= 0)) {
				out.append((char) c);
			} else {
				out.append('%').append(String.format("%02X", c));
			}
		}
		return out.toString();
	}

	/**
	 * The text as a browser would read the scheme: character references decoded and white space/control characters
	 * removed, so "java&#115;cript:" and "java\tscript:" are recognised.
	 */
	static String normalizeForCheck(String text) {
		StringBuilder decoded = new StringBuilder();
		Matcher m = ENTITY.matcher(text);
		int last = 0;
		while (m.find()) {
			decoded.append(text, last, m.start());
			last = m.end();
			String hex = m.group(1);
			String dec = m.group(2);
			String name = m.group(3);
			if (hex != null || dec != null) {
				try {
					int cp = hex != null ? Integer.parseInt(hex, 16) : Integer.parseInt(dec);
					if (Character.isValidCodePoint(cp)) {
						decoded.appendCodePoint(cp);
					}
				} catch (NumberFormatException e) {
					// ignore
				}
			} else if (name.equalsIgnoreCase("colon")) {
				decoded.append(':');
			} else {
				decoded.append(' '); // Tab, NewLine, nbsp: removed below
			}
		}
		decoded.append(text, last, text.length());
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < decoded.length(); i++) {
			char c = decoded.charAt(i);
			if (c > 0x20 && c != 0x7f && c != 0xA0) {
				out.append(c);
			}
		}
		return out.toString();
	}
}
