package com.ecmd.plugin.editors;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.rules.IPartitionTokenScanner;
import org.eclipse.jface.text.rules.IToken;
import org.eclipse.jface.text.rules.Token;

/**
 * Splits a Markdown document into fenced code blocks (three backticks or tildes, up to the closing fence) and
 * everything else. The state is derived from the start of the document, so a partial rescan is always right.
 */
final class MarkdownPartitionScanner implements IPartitionTokenScanner {

	/** Content type of fenced code blocks, including both fence lines. */
	static final String FENCED_CODE = "__markdown_fenced_code";

	private static final Pattern OPEN = Pattern.compile("^ {0,3}(`{3,}|~{3,})(.*)$");

	private record Segment(int offset, int length, IToken token) {
	}

	private final IToken fenced = new Token(FENCED_CODE);
	private final IToken normal = new Token(IDocument.DEFAULT_CONTENT_TYPE);

	private List<Segment> segments = List.of();
	private int next;
	private int tokenOffset;
	private int tokenLength;
	private int rangeEnd;

	@Override
	public void setPartialRange(IDocument document, int offset, int length, String contentType, int partitionOffset) {
		setRange(document, offset, length);
	}

	@Override
	public void setRange(IDocument document, int offset, int length) {
		rangeEnd = offset + length;
		segments = new ArrayList<>();
		next = 0;
		tokenOffset = offset;
		tokenLength = 0;
		try {
			scan(document, offset, rangeEnd);
		} catch (BadLocationException e) {
			segments.clear();
			segments.add(new Segment(offset, length, normal));
		}
	}

	private void scan(IDocument document, int from, int to) throws BadLocationException {
		int lines = document.getNumberOfLines();
		char fenceChar = 0;
		int fenceLength = 0;
		int fenceStart = 0;
		int normalStart = 0;
		for (int line = 0; line < lines; line++) {
			int start = document.getLineOffset(line);
			int lineLength = document.getLineLength(line); // including the delimiter
			if (start >= to && fenceChar == 0) {
				break;
			}
			String text = document.get(start, document.getLineInformation(line).getLength());
			if (fenceChar == 0) {
				Matcher open = OPEN.matcher(text);
				if (open.matches() && !(open.group(1).charAt(0) == '`' && open.group(2).indexOf('`') >= 0)) {
					add(normalStart, start, from, to, normal);
					fenceChar = open.group(1).charAt(0);
					fenceLength = open.group(1).length();
					fenceStart = start;
				}
			} else if (isClosing(text, fenceChar, fenceLength)) {
				add(fenceStart, start + lineLength, from, to, fenced);
				fenceChar = 0;
				normalStart = start + lineLength;
			}
		}
		int end = document.getLength();
		if (fenceChar != 0) {
			add(fenceStart, end, from, to, fenced);
		} else {
			add(normalStart, end, from, to, normal);
		}
		if (segments.isEmpty()) {
			segments.add(new Segment(from, to - from, normal));
		}
	}

	private static boolean isClosing(String text, char fenceChar, int fenceLength) {
		int i = 0;
		while (i < text.length() && i < 3 && text.charAt(i) == ' ') {
			i++;
		}
		int run = 0;
		while (i + run < text.length() && text.charAt(i + run) == fenceChar) {
			run++;
		}
		return run >= fenceLength && text.substring(i + run).isBlank();
	}

	/** Adds the part of [start, end) that lies inside [from, to). */
	private void add(int start, int end, int from, int to, IToken token) {
		int s = Math.max(start, from);
		int e = Math.min(end, to);
		if (e > s) {
			segments.add(new Segment(s, e - s, token));
		}
	}

	@Override
	public IToken nextToken() {
		if (next >= segments.size()) {
			tokenOffset = rangeEnd;
			tokenLength = 0;
			return Token.EOF;
		}
		Segment s = segments.get(next++);
		tokenOffset = s.offset();
		tokenLength = s.length();
		return s.token();
	}

	@Override
	public int getTokenOffset() {
		return tokenOffset;
	}

	@Override
	public int getTokenLength() {
		return tokenLength;
	}
}
