package com.ecmd.plugin.editors;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.IVerticalRuler;
import org.eclipse.jface.text.source.projection.ProjectionSupport;
import org.eclipse.jface.text.source.projection.ProjectionViewer;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.util.PropertyChangeEvent;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.editors.text.EditorsUI;
import org.eclipse.ui.editors.text.TextEditor;
import org.eclipse.ui.texteditor.AbstractTextEditor;
import org.eclipse.ui.texteditor.IDocumentProvider;

import com.ecmd.plugin.Activator;
import com.ecmd.plugin.preferences.PreferenceConstants;
import com.ecmd.plugin.preview.PreviewColors;

/**
 * The "Markdown Source" page of {@link MarkdownEditor}: a normal Eclipse text editor (line numbers, undo/redo,
 * find, spell checking, ...) with Markdown colouring, folding and soft wrapping.
 */
public class MarkdownSourceEditor extends TextEditor {

	/** Key binding context declared in plugin.xml (child of the text editor scope). */
	public static final String CONTEXT_ID = "com.ecmd.plugin.contexts.editor";

	private MarkdownSourceViewerConfiguration configuration;
	private ProjectionSupport projectionSupport;
	private MarkdownFolding folding;

	@Override
	protected void initializeEditor() {
		super.initializeEditor();
		IPreferenceStore store = getPreferenceStore();
		if (store == null) {
			store = EditorsUI.getPreferenceStore();
		}
		configuration = new MarkdownSourceViewerConfiguration(this, store);
		setSourceViewerConfiguration(configuration);
	}

	@Override
	protected void initializeKeyBindingScopes() {
		setKeyBindingScopes(new String[] { CONTEXT_ID });
	}

	@Override
	protected ISourceViewer createSourceViewer(Composite parent, IVerticalRuler ruler, int styles) {
		fAnnotationAccess = getAnnotationAccess();
		fOverviewRuler = createOverviewRuler(getSharedColors());
		ProjectionViewer viewer = new ProjectionViewer(parent, ruler, getOverviewRuler(), isOverviewRulerVisible(),
				styles);
		getSourceViewerDecorationSupport(viewer);
		return viewer;
	}

	@Override
	public void createPartControl(Composite parent) {
		super.createPartControl(parent);
		ProjectionViewer viewer = (ProjectionViewer) getSourceViewer();
		projectionSupport = new ProjectionSupport(viewer, getAnnotationAccess(), getSharedColors());
		projectionSupport.install();
		folding = new MarkdownFolding(viewer, Activator.getDefault().getPreferenceStore());
		Activator.getDefault().getPreferenceStore().addPropertyChangeListener(colouringListener);
	}

	/** Re-colour at once when "Markdown source colouring" is changed in the preferences. */
	private final IPropertyChangeListener colouringListener = event -> {
		if (PreferenceConstants.SOURCE_COLORS.equals(event.getProperty())) {
			Display.getDefault().asyncExec(this::recolour);
		}
	};

	private void recolour() {
		ISourceViewer viewer = getSourceViewer();
		if (configuration != null && viewer != null && viewer.getTextWidget() != null
				&& !viewer.getTextWidget().isDisposed()) {
			configuration.refreshColors();
			viewer.invalidateTextPresentation();
		}
	}

	/** True for the colour scheme, false for plain text with bold headings (the default). */
	boolean isColorfulSource() {
		return PreferenceConstants.SOURCE_COLORFUL
				.equals(Activator.getDefault().getPreferenceStore().getString(PreferenceConstants.SOURCE_COLORS));
	}

	@Override
	protected boolean getInitialWordWrapStatus() {
		return Activator.getDefault().getPreferenceStore().getBoolean(PreferenceConstants.WORD_WRAP);
	}

	/**
	 * Markdown files get their fenced-code partitioning from {@link MarkdownDocumentSetup} when the document is
	 * created. For any other file opened with this editor it is installed here, and the text is coloured again.
	 */
	@Override
	protected void doSetInput(IEditorInput input) throws CoreException {
		super.doSetInput(input);
		IDocument document = getDocument();
		ISourceViewer viewer = getSourceViewer();
		if (document != null && MarkdownDocumentSetup.install(document) && viewer != null && viewer.getTextWidget() != null
				&& !viewer.getTextWidget().isDisposed()) {
			viewer.invalidateTextPresentation();
		}
	}

	@Override
	protected void handlePreferenceStoreChanged(PropertyChangeEvent event) {
		super.handlePreferenceStoreChanged(event);
		String property = event.getProperty();
		if (AbstractTextEditor.PREFERENCE_COLOR_BACKGROUND.equals(property)
				|| AbstractTextEditor.PREFERENCE_COLOR_BACKGROUND_SYSTEM_DEFAULT.equals(property)
				|| AbstractTextEditor.PREFERENCE_COLOR_FOREGROUND.equals(property)
				|| AbstractTextEditor.PREFERENCE_COLOR_FOREGROUND_SYSTEM_DEFAULT.equals(property)) {
			Display display = Display.getDefault();
			display.asyncExec(() -> {
				ISourceViewer viewer = getSourceViewer();
				if (configuration != null && viewer != null && viewer.getTextWidget() != null
						&& !viewer.getTextWidget().isDisposed()) {
					configuration.refreshColors();
					viewer.invalidateTextPresentation();
				}
			});
		}
	}

	@Override
	public void dispose() {
		if (Activator.getDefault() != null) {
			Activator.getDefault().getPreferenceStore().removePropertyChangeListener(colouringListener);
		}
		if (folding != null) {
			folding.dispose();
			folding = null;
		}
		if (projectionSupport != null) {
			projectionSupport.dispose();
			projectionSupport = null;
		}
		super.dispose();
	}

	// ---------------------------------------------------------------- state for the preview

	/** The document being edited (including unsaved changes), or null. */
	public IDocument getDocument() {
		IDocumentProvider provider = getDocumentProvider();
		return provider == null || getEditorInput() == null ? null : provider.getDocument(getEditorInput());
	}

	private StyledText widget() {
		ISourceViewer viewer = getSourceViewer();
		StyledText text = viewer == null ? null : viewer.getTextWidget();
		return text == null || text.isDisposed() ? null : text;
	}

	/** Background colour of the editor as 0xRRGGBB, or white if the editor is not shown yet. */
	public int getBackgroundRgb() {
		StyledText text = widget();
		return text == null ? 0xFFFFFF : pack(text.getBackground().getRGB());
	}

	/** Text colour of the editor as 0xRRGGBB, or black if the editor is not shown yet. */
	public int getForegroundRgb() {
		StyledText text = widget();
		return text == null ? 0x000000 : pack(text.getForeground().getRGB());
	}

	boolean isDarkBackground() {
		return PreviewColors.luminance(getBackgroundRgb()) < 0.5;
	}

	private static int pack(RGB rgb) {
		return (rgb.red << 16) | (rgb.green << 8) | rgb.blue;
	}

	// ---------------------------------------------------------------- Ctrl+B & co.

	/**
	 * Wraps the selection in {@code prefix ... suffix}, leaving the caret behind the suffix. Without a
	 * selection it inserts {@code prefix + suffix} and puts the caret between them.
	 */
	public void wrapSelection(String prefix, String suffix) {
		if (!isEditable() || !validateEditorInputState()) {
			return;
		}
		ITextSelection selection = (ITextSelection) getSelectionProvider().getSelection();
		IDocument document = getDocument();
		if (document == null) {
			return;
		}
		int offset = selection.getOffset();
		int length = selection.getLength();
		try {
			if (length > 0) {
				String selected = document.get(offset, length);
				document.replace(offset, length, prefix + selected + suffix);
				selectAndReveal(offset + prefix.length() + selected.length() + suffix.length(), 0);
			} else {
				document.replace(offset, 0, prefix + suffix);
				selectAndReveal(offset + prefix.length(), 0);
			}
		} catch (BadLocationException e) {
			Activator.log("Cannot insert " + prefix + suffix, e);
		}
	}
}
