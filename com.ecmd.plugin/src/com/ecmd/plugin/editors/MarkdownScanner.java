package com.ecmd.plugin.editors;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.TextAttribute;
import org.eclipse.jface.text.rules.IToken;
import org.eclipse.jface.text.rules.ITokenScanner;
import org.eclipse.jface.text.rules.Token;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;

/**
 * Colours the Markdown outside of fenced code blocks, line by line: headings, quotes, list markers, tables,
 * rules, code spans, links, bold, italic and strikethrough.
 */
final class MarkdownScanner implements ITokenScanner {

	static final int BOLD = 1;
	static final int ITALIC = 2;
	static final int STRIKE = 4;
	static final int CODE = 8;
	static final int LINK = 16;
	static final int HEADING = 32;
	static final int QUOTE = 64;
	static final int MARKER = 128;
	static final int TABLE = 256;
	static final int RULE = 512;
	static final int TAG = 1024;

	private static final Pattern HEADING_RE = Pattern.compile("^ {0,3}#{1,6}(?:[ \\t]+|$)");
	private static final Pattern QUOTE_RE = Pattern.compile("^ {0,3}(?:>[ \\t]?)+");
	private static final Pattern RULE_RE = Pattern.compile("^ {0,3}(?:([-*_])(?:[ \\t]*\\1){2,}|=+|-+)[ \\t]*$");
	private static final Pattern LIST_RE = Pattern.compile("^[ \\t]*([-+*]|\\d{1,9}[.)])(?=[ \\t])");
	private static final Pattern TABLE_DELIM_RE = Pattern
			.compile("^\\s*\\|?\\s*:?-+:?\\s*(?:\\|\\s*:?-+:?\\s*)*\\|?\\s*$");
	private static final Pattern CODE_RE = Pattern.compile("(`+)(?!`)(.+?)(?<!`)\\1(?!`)");
	private static final Pattern LINK_RE = Pattern
			.compile("!?\\[(?:[^\\]\\\\]|\\\\.)*\\](?:\\([^)\\n]*\\)|\\[[^\\]]*\\])|<(?:https?://|mailto:)[^>\\s]+>"
					+ "|\\bhttps?://[^\\s<>)\\]]+");
	private static final Pattern BOLD_RE = Pattern.compile("(\\*\\*|__)(?=\\S)(.+?)(?<=\\S)\\1");
	private static final Pattern ITALIC_RE = Pattern.compile(
			"(?<![*\\w])\\*(?![\\s*])(.+?)(?<![\\s*])\\*(?![*\\w])|(?<![_\\w])_(?![\\s_])(.+?)(?<![\\s_])_(?![_\\w])");
	private static final Pattern STRIKE_RE = Pattern.compile("~~(?=\\S)(.+?)(?<=\\S)~~");
	private static final Pattern TAG_RE = Pattern.compile("</?[a-zA-Z][^<>]*>");

	private final BooleanSupplier darkBackground;
	private final BooleanSupplier colorful;
	private final Map<Integer, IToken> tokens = new HashMap<>();
	private MarkdownPalette palette;

	private IDocument document;
	private int position;
	private int end;
	private int tokenOffset;
	private int tokenLength;

	// the analysed line
	private int lineStart = -1;
	private int lineLength;
	private int[] styles = new int[0];

	/**
	 * @param darkBackground whether the editor background is dark (chooses the palette)
	 * @param colorful       true for the colour scheme; false for plain text with bold headings only
	 */
	MarkdownScanner(BooleanSupplier darkBackground, BooleanSupplier colorful) {
		this.darkBackground = darkBackground;
		this.colorful = colorful;
	}

	/** Forget the colours (the editor colours or theme changed). */
	void refresh() {
		tokens.clear();
		palette = null;
		lineStart = -1;
	}

	private MarkdownPalette palette() {
		if (palette == null) {
			palette = MarkdownPalette.of(darkBackground.getAsBoolean());
		}
		return palette;
	}

	@Override
	public void setRange(IDocument document, int offset, int length) {
		this.document = document;
		this.position = offset;
		this.end = offset + length;
		this.lineStart = -1;
		this.tokenOffset = offset;
		this.tokenLength = 0;
	}

	@Override
	public IToken nextToken() {
		if (position >= end) {
			tokenOffset = end;
			tokenLength = 0;
			return Token.EOF;
		}
		try {
			if (lineStart < 0 || position < lineStart || position >= lineStart + lineLength + delimiterLength()) {
				analyse(position);
			}
		} catch (BadLocationException e) {
			tokenOffset = position;
			tokenLength = end - position;
			position = end;
			return token(0);
		}
		int column = position - lineStart;
		int style;
		int stop;
		if (column >= lineLength) { // the line delimiter
			style = 0;
			stop = Math.min(end, lineStart + lineLength + delimiterLength());
		} else {
			style = styles[column];
			int j = column + 1;
			while (j < lineLength && lineStart + j < end && styles[j] == style) {
				j++;
			}
			stop = Math.min(end, lineStart + j);
		}
		tokenOffset = position;
		tokenLength = stop - position;
		position = stop;
		return token(style);
	}

	private int delimiterLength;

	private int delimiterLength() {
		return delimiterLength;
	}

	@Override
	public int getTokenOffset() {
		return tokenOffset;
	}

	@Override
	public int getTokenLength() {
		return tokenLength;
	}

	private void analyse(int offset) throws BadLocationException {
		IRegion info = document.getLineInformationOfOffset(offset);
		lineStart = info.getOffset();
		lineLength = info.getLength();
		int line = document.getLineOfOffset(offset);
		delimiterLength = document.getLineLength(line) - lineLength;
		styles = computeStyles(document.get(lineStart, lineLength));
	}

	// ------------------------------------------------------------------ line analysis

	static int[] computeStyles(String text) {
		int length = text.length();
		int[] st = new int[length];
		if (length == 0) {
			return st;
		}
		boolean[] protectedChars = new boolean[length];
		if (RULE_RE.matcher(text).find()) {
			fill(st, 0, length, RULE);
			return st;
		}
		boolean heading = HEADING_RE.matcher(text).find();
		boolean quote = false;
		Matcher m = QUOTE_RE.matcher(text);
		if (!heading && m.find()) {
			quote = true;
			fill(st, m.start(), m.end(), MARKER);
			fill(protectedChars, m.start(), m.end());
		} else if (!heading && (m = LIST_RE.matcher(text)).find()) {
			fill(st, m.start(1), m.end(1), MARKER);
			fill(protectedChars, m.start(1), m.end(1));
		}
		boolean hasPipe = text.indexOf('|') >= 0;
		if (hasPipe && TABLE_DELIM_RE.matcher(text).matches()) {
			fill(st, 0, length, TABLE);
			return st;
		}

		paint(CODE_RE, text, st, protectedChars, CODE, true);
		if (hasPipe && text.stripLeading().startsWith("|")) {
			for (int i = 0; i < length; i++) {
				if (text.charAt(i) == '|' && !protectedChars[i]) {
					st[i] |= TABLE;
				}
			}
		}
		paint(LINK_RE, text, st, protectedChars, LINK, false);
		paint(BOLD_RE, text, st, protectedChars, BOLD, false);
		paint(ITALIC_RE, text, st, protectedChars, ITALIC, false);
		paint(STRIKE_RE, text, st, protectedChars, STRIKE, false);
		paint(TAG_RE, text, st, protectedChars, TAG, false);
		if (heading) {
			for (int i = 0; i < length; i++) {
				st[i] |= HEADING;
			}
		} else if (quote) {
			for (int i = 0; i < length; i++) {
				if ((st[i] & MARKER) == 0) {
					st[i] |= QUOTE;
				}
			}
		}
		return st;
	}

	private static void paint(Pattern pattern, String text, int[] st, boolean[] protectedChars, int flag, boolean protect) {
		Matcher m = pattern.matcher(text);
		while (m.find()) {
			if (protectedChars[m.start()]) {
				continue;
			}
			for (int i = m.start(); i < m.end(); i++) {
				if (!protectedChars[i]) {
					st[i] |= flag;
					if (protect) {
						protectedChars[i] = true;
					}
				}
			}
		}
	}

	private static void fill(int[] a, int from, int to, int value) {
		for (int i = from; i < to; i++) {
			a[i] |= value;
		}
	}

	private static void fill(boolean[] a, int from, int to) {
		for (int i = from; i < to; i++) {
			a[i] = true;
		}
	}

	// ------------------------------------------------------------------ tokens

	private IToken token(int style) {
		return tokens.computeIfAbsent(style, s -> new Token(attribute(s)));
	}

	private TextAttribute attribute(int s) {
		if (!colorful.getAsBoolean()) {
			// the editor's own text colour everywhere, only the headings bold
			return new TextAttribute(null, null, (s & HEADING) != 0 ? SWT.BOLD : SWT.NORMAL);
		}
		MarkdownPalette p = palette();
		Color color = null;
		if ((s & CODE) != 0) {
			color = p.code;
		} else if ((s & LINK) != 0) {
			color = p.link;
		} else if ((s & HEADING) != 0) {
			color = p.heading;
		} else if ((s & MARKER) != 0) {
			color = p.marker;
		} else if ((s & QUOTE) != 0) {
			color = p.quote;
		} else if ((s & TABLE) != 0) {
			color = p.table;
		} else if ((s & RULE) != 0) {
			color = p.rule;
		} else if ((s & TAG) != 0) {
			color = p.tag;
		}
		int font = SWT.NORMAL;
		if ((s & (BOLD | HEADING | MARKER)) != 0) {
			font |= SWT.BOLD;
		}
		if ((s & ITALIC) != 0) {
			font |= SWT.ITALIC;
		}
		if ((s & STRIKE) != 0) {
			font |= TextAttribute.STRIKETHROUGH;
		}
		return new TextAttribute(color, null, font);
	}
}
