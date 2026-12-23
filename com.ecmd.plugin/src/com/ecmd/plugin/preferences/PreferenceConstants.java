package com.ecmd.plugin.preferences;

/** Preference keys of EcMD (Window &gt; Preferences &gt; EcMD). */
public final class PreferenceConstants {

	private PreferenceConstants() {
	}

	/** "auto" (follow the editor colours), "light" or "dark". */
	public static final String PREVIEW_THEME = "com.ecmd.plugin.previewTheme";
	public static final String THEME_AUTO = "auto";
	public static final String THEME_LIGHT = "light";
	public static final String THEME_DARK = "dark";

	/** Body font size of the preview, in pixels. */
	public static final String PREVIEW_FONT_SIZE = "com.ecmd.plugin.previewFontSize";

	/**
	 * Colouring of the Markdown source: "minimal" (plain text, only headings bold, like a plain Eclipse text editor)
	 * or "colorful" (headings, code, links, quotes, list markers and table pipes in colour).
	 */
	public static final String SOURCE_COLORS = "com.ecmd.plugin.sourceColors";
	public static final String SOURCE_MINIMAL = "minimal";
	public static final String SOURCE_COLORFUL = "colorful";

	/** Fold headings and fenced code blocks in the source. */
	public static final String CODE_FOLDING = "com.ecmd.plugin.codeFolding";

	/** Open Markdown files with soft line wrapping. */
	public static final String WORD_WRAP = "com.ecmd.plugin.wordWrap";
}
