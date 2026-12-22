package com.ecmd.plugin.preview;

import java.util.Locale;

/** The colours of the preview page. Derived from a background and a text colour so it matches the editor. */
public record PreviewColors(boolean dark, String bg, String fg, String link, String muted, String border,
		String headerBg, String zebra, String codeBg, String quoteBorder, String accent) {

	/** GitHub-like light colours. */
	public static PreviewColors lightTheme() {
		return of(0xFFFFFF, 0x1F2328);
	}

	/** GitHub-like dark colours. */
	public static PreviewColors darkTheme() {
		return of(0x0D1117, 0xE6EDF3);
	}

	/** Colours for the given background and text colours (0xRRGGBB); light or dark depending on the background. */
	public static PreviewColors of(int bgRgb, int fgRgb) {
		boolean dark = luminance(bgRgb) < 0.5;
		return new PreviewColors(dark, hex(bgRgb), hex(fgRgb), dark ? "#58A6FF" : "#0969DA",
				hex(mix(fgRgb, bgRgb, 0.62)), hex(mix(fgRgb, bgRgb, 0.20)), hex(mix(fgRgb, bgRgb, 0.07)),
				hex(mix(fgRgb, bgRgb, 0.035)), hex(mix(fgRgb, bgRgb, 0.10)), hex(mix(fgRgb, bgRgb, 0.28)),
				dark ? "#79C0FF" : "#0550AE");
	}

	/** Relative luminance, 0 (black) to 1 (white). */
	public static double luminance(int rgb) {
		double r = ((rgb >> 16) & 0xff) / 255.0;
		double g = ((rgb >> 8) & 0xff) / 255.0;
		double b = (rgb & 0xff) / 255.0;
		return 0.2126 * r + 0.7152 * g + 0.0722 * b;
	}

	/** amount of {@code a} mixed into {@code b}. */
	static int mix(int a, int b, double amount) {
		int result = 0;
		for (int shift = 16; shift >= 0; shift -= 8) {
			int ca = (a >> shift) & 0xff;
			int cb = (b >> shift) & 0xff;
			result |= (int) Math.round(cb + (ca - cb) * amount) << shift;
		}
		return result;
	}

	static String hex(int rgb) {
		return String.format(Locale.ROOT, "#%06X", rgb & 0xFFFFFF);
	}
}
