package com.ecmd.plugin.editors;

import org.eclipse.jface.resource.ColorRegistry;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;

/** Syntax colours of the Markdown source, one set for light and one for dark editor backgrounds. */
final class MarkdownPalette {

	final Color heading;
	final Color link;
	final Color code;
	final Color quote;
	final Color marker;
	final Color table;
	final Color rule;
	final Color tag;

	private MarkdownPalette(boolean dark) {
		String set = dark ? "dark." : "light.";
		heading = color(set + "heading", dark ? new RGB(0x79, 0xC0, 0xFF) : new RGB(0x05, 0x50, 0xAE));
		link = color(set + "link", dark ? new RGB(0x58, 0xA6, 0xFF) : new RGB(0x09, 0x69, 0xDA));
		code = color(set + "code", dark ? new RGB(0xFF, 0xA6, 0x57) : new RGB(0xA3, 0x32, 0x0B));
		quote = color(set + "quote", dark ? new RGB(0x8B, 0x94, 0x9E) : new RGB(0x57, 0x60, 0x6A));
		marker = color(set + "marker", dark ? new RGB(0xFF, 0x7B, 0x72) : new RGB(0xBC, 0x4C, 0x00));
		table = color(set + "table", dark ? new RGB(0xD2, 0xA8, 0xFF) : new RGB(0x82, 0x50, 0xDF));
		rule = color(set + "rule", dark ? new RGB(0x6E, 0x76, 0x81) : new RGB(0x8C, 0x95, 0x9F));
		tag = color(set + "tag", dark ? new RGB(0x8B, 0x94, 0x9E) : new RGB(0x6E, 0x77, 0x81));
	}

	static MarkdownPalette of(boolean dark) {
		return new MarkdownPalette(dark);
	}

	private static Color color(String key, RGB rgb) {
		ColorRegistry registry = JFaceResources.getColorRegistry();
		String id = "com.ecmd.plugin.markdown." + key;
		if (!registry.hasValueFor(id)) {
			registry.put(id, rgb);
		}
		return registry.get(id);
	}
}
