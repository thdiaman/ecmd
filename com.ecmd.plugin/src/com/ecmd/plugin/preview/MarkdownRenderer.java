package com.ecmd.plugin.preview;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.commonmark.Extension;
import org.commonmark.ext.autolink.AutolinkExtension;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.ext.task.list.items.TaskListItemsExtension;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Code;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Heading;
import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.Image;
import org.commonmark.node.Link;
import org.commonmark.node.Node;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.Text;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.NodeRenderer;
import org.commonmark.renderer.html.AttributeProvider;
import org.commonmark.renderer.html.HtmlNodeRendererContext;
import org.commonmark.renderer.html.HtmlRenderer;
import org.commonmark.renderer.html.HtmlWriter;

/** Markdown (CommonMark plus the GFM tables, strikethrough, task lists and autolinks) to an HTML page. */
public final class MarkdownRenderer {

	private MarkdownRenderer() {
	}

	private static final List<Extension> EXTENSIONS = List.of(TablesExtension.create(), StrikethroughExtension.create(),
			TaskListItemsExtension.create(), AutolinkExtension.create());
	private static final Parser PARSER = Parser.builder().extensions(EXTENSIONS).build();

	/** The HTML fragment for the document (no html/head/body). */
	public static String renderBody(String markdown, UrlResolver resolver) {
		if (markdown.startsWith("﻿")) {
			markdown = markdown.substring(1);
		}
		Node document = PARSER.parse(markdown);
		HtmlRenderer renderer = HtmlRenderer.builder().extensions(EXTENSIONS).sanitizeUrls(true).percentEncodeUrls(true)
				.escapeHtml(false).attributeProviderFactory(context -> new Attributes(resolver))
				.nodeRendererFactory(context -> new RawHtml(context, resolver)).build();
		return renderer.render(document);
	}

	/** A complete HTML page (UTF-8) for the document. */
	public static String renderPage(String markdown, UrlResolver resolver, PreviewColors colors, int fontSize) {
		String body = renderBody(markdown, resolver);
		return "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n"
				+ "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; img-src file: http: https: data:; "
				+ "style-src 'unsafe-inline'\">\n"
				+ "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
				+ "<meta name=\"color-scheme\" content=\"" + (colors.dark() ? "dark" : "light") + "\">\n<style>\n"
				+ PreviewCss.build(colors, fontSize) + "</style>\n</head>\n<body>\n<main class=\"markdown-body\">\n" + body
				+ "</main>\n</body>\n</html>\n";
	}

	/** Heading ids (GitHub style) and resolved link and image URLs. */
	private static final class Attributes implements AttributeProvider {
		private final UrlResolver resolver;
		private final Set<String> usedIds = new HashSet<>();

		Attributes(UrlResolver resolver) {
			this.resolver = resolver;
		}

		@Override
		public void setAttributes(Node node, String tagName, Map<String, String> attributes) {
			if (node instanceof Heading heading) {
				attributes.put("id", uniqueId(slug(textOf(heading))));
			} else if (node instanceof Link) {
				String href = attributes.get("href");
				if (href != null && !href.isEmpty()) {
					String resolved = resolver.resolve(href, UrlResolver.Kind.LINK);
					attributes.put("href", resolved);
					if (UrlResolver.isExternal(resolved)) {
						attributes.put("rel", "noopener noreferrer");
					}
				}
			} else if (node instanceof Image) {
				String src = attributes.get("src");
				if (src != null && !src.isEmpty()) {
					attributes.put("src", resolver.resolve(src, UrlResolver.Kind.IMAGE));
				}
			}
		}

		private String uniqueId(String base) {
			String start = base.isEmpty() ? "section" : base;
			String id = start;
			for (int i = 1; !usedIds.add(id); i++) {
				id = start + "-" + i;
			}
			return id;
		}

		private static String textOf(Node node) {
			StringBuilder text = new StringBuilder();
			node.accept(new AbstractVisitor() {
				@Override
				public void visit(Text t) {
					text.append(t.getLiteral());
				}

				@Override
				public void visit(Code c) {
					text.append(c.getLiteral());
				}

				@Override
				public void visit(SoftLineBreak b) {
					text.append(' ');
				}

				@Override
				public void visit(HardLineBreak b) {
					text.append(' ');
				}
			});
			return text.toString();
		}

		/** GitHub's anchor rule: lower case, drop punctuation, spaces become hyphens. */
		static String slug(String text) {
			StringBuilder out = new StringBuilder();
			for (char c : text.strip().toLowerCase(Locale.ROOT).toCharArray()) {
				if (Character.isLetterOrDigit(c) || c == '_' || c == '-' || Character.getType(c) == Character.NON_SPACING_MARK) {
					out.append(c);
				} else if (c == ' ') {
					out.append('-');
				}
			}
			return out.toString();
		}
	}

	/** Sends raw HTML of the document through {@link HtmlFilter}. */
	private static final class RawHtml implements NodeRenderer {
		private final HtmlWriter writer;
		private final UrlResolver resolver;

		RawHtml(HtmlNodeRendererContext context, UrlResolver resolver) {
			this.writer = context.getWriter();
			this.resolver = resolver;
		}

		@Override
		public Set<Class<? extends Node>> getNodeTypes() {
			return Set.of(HtmlBlock.class, HtmlInline.class);
		}

		@Override
		public void render(Node node) {
			if (node instanceof HtmlBlock block) {
				writer.line();
				writer.raw(HtmlFilter.filter(block.getLiteral(), resolver));
				writer.line();
			} else if (node instanceof HtmlInline inline) {
				writer.raw(HtmlFilter.filter(inline.getLiteral(), resolver));
			}
		}
	}
}
