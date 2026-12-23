package com.ecmd.plugin.editors;

import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.TextAttribute;
import org.eclipse.jface.text.presentation.IPresentationReconciler;
import org.eclipse.jface.text.presentation.PresentationReconciler;
import org.eclipse.jface.text.rules.DefaultDamagerRepairer;
import org.eclipse.jface.text.rules.RuleBasedScanner;
import org.eclipse.jface.text.rules.Token;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.ui.editors.text.TextSourceViewerConfiguration;

/** Syntax colouring of the Markdown source. Spell checking and the rest come from the text editor defaults. */
final class MarkdownSourceViewerConfiguration extends TextSourceViewerConfiguration {

	static final String PARTITIONING = "com.ecmd.plugin.markdown.partitioning";

	private final MarkdownSourceEditor editor;
	private final MarkdownScanner scanner;
	private final FencedCodeScanner fencedScanner;

	MarkdownSourceViewerConfiguration(MarkdownSourceEditor editor, IPreferenceStore store) {
		super(store);
		this.editor = editor;
		this.scanner = new MarkdownScanner(editor::isDarkBackground, editor::isColorfulSource);
		this.fencedScanner = new FencedCodeScanner();
	}

	/** Fenced code blocks: one colour for the whole block. */
	private final class FencedCodeScanner extends RuleBasedScanner {
		void refresh() {
			// minimal: fenced code keeps the editor's own text colour
			setDefaultReturnToken(new Token(new TextAttribute(
					editor.isColorfulSource() ? MarkdownPalette.of(editor.isDarkBackground()).code : null)));
		}
	}

	/** Recompute the colours (editor colours or theme changed). */
	void refreshColors() {
		scanner.refresh();
		fencedScanner.refresh();
	}

	@Override
	public String getConfiguredDocumentPartitioning(ISourceViewer sourceViewer) {
		return PARTITIONING;
	}

	@Override
	public String[] getConfiguredContentTypes(ISourceViewer sourceViewer) {
		return new String[] { IDocument.DEFAULT_CONTENT_TYPE, MarkdownPartitionScanner.FENCED_CODE };
	}

	@Override
	public IPresentationReconciler getPresentationReconciler(ISourceViewer sourceViewer) {
		fencedScanner.refresh();
		PresentationReconciler reconciler = new PresentationReconciler();
		reconciler.setDocumentPartitioning(getConfiguredDocumentPartitioning(sourceViewer));
		DefaultDamagerRepairer text = new DefaultDamagerRepairer(scanner);
		reconciler.setDamager(text, IDocument.DEFAULT_CONTENT_TYPE);
		reconciler.setRepairer(text, IDocument.DEFAULT_CONTENT_TYPE);
		DefaultDamagerRepairer fenced = new DefaultDamagerRepairer(fencedScanner);
		reconciler.setDamager(fenced, MarkdownPartitionScanner.FENCED_CODE);
		reconciler.setRepairer(fenced, MarkdownPartitionScanner.FENCED_CODE);
		return reconciler;
	}
}
