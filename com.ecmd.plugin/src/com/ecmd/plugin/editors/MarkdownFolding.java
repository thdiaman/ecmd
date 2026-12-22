package com.ecmd.plugin.editors;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextInputListener;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.source.projection.IProjectionPosition;
import org.eclipse.jface.text.source.projection.ProjectionAnnotation;
import org.eclipse.jface.text.source.projection.ProjectionAnnotationModel;
import org.eclipse.jface.text.source.projection.ProjectionViewer;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.swt.widgets.Display;

import com.ecmd.plugin.preferences.PreferenceConstants;

/** Fold markers in the gutter for headings (up to the next heading of the same or a higher level) and fenced code. */
final class MarkdownFolding implements ITextInputListener, IDocumentListener {

	private static final int DELAY_MILLIS = 300;
	private static final Pattern HEADING = Pattern.compile("^ {0,3}(#{1,6})[ \\t]+(\\S.*)$");
	private static final Pattern FENCE_OPEN = Pattern.compile("^ {0,3}(`{3,}|~{3,})(.*)$");

	private record Fold(String key, int start, int end) {
	}

	/** The folded part starts at the line after the heading or opening fence, so that line stays visible. */
	private static final class FoldPosition extends Position implements IProjectionPosition {
		FoldPosition(int offset, int length) {
			super(offset, length);
		}

		@Override
		public IRegion[] computeProjectionRegions(IDocument document) throws BadLocationException {
			int bodyLine = document.getLineOfOffset(getOffset()) + 1;
			if (bodyLine >= document.getNumberOfLines()) {
				return null;
			}
			int start = document.getLineOffset(bodyLine);
			int stop = getOffset() + getLength();
			return start < stop ? new IRegion[] { new Region(start, stop - start) } : null;
		}

		@Override
		public int computeCaptionOffset(IDocument document) {
			return 0;
		}
	}

	private final ProjectionViewer viewer;
	private final Display display;
	private final IPreferenceStore preferences;
	private final Runnable refresh = this::update;
	private final IPropertyChangeListener preferenceListener = event -> {
		if (PreferenceConstants.CODE_FOLDING.equals(event.getProperty())) {
			onDisplay(this::updatePreference);
		}
	};

	private IDocument document;
	private boolean disposed;
	private Map<String, ProjectionAnnotation> annotations = new HashMap<>();

	MarkdownFolding(ProjectionViewer viewer, IPreferenceStore preferences) {
		this.viewer = viewer;
		this.preferences = preferences;
		this.display = viewer.getControl().getDisplay();
		viewer.addTextInputListener(this);
		preferences.addPropertyChangeListener(preferenceListener);
		inputDocumentChanged(null, viewer.getDocument());
	}

	void dispose() {
		disposed = true;
		display.timerExec(-1, refresh);
		viewer.removeTextInputListener(this);
		preferences.removePropertyChangeListener(preferenceListener);
		if (document != null) {
			document.removeDocumentListener(this);
		}
		document = null;
	}

	@Override
	public void inputDocumentAboutToBeChanged(IDocument previous, IDocument next) {
		display.timerExec(-1, refresh);
		if (document != null) {
			document.removeDocumentListener(this);
		}
		document = null;
		annotations = new HashMap<>();
	}

	@Override
	public void inputDocumentChanged(IDocument previous, IDocument next) {
		document = next;
		if (document != null) {
			document.addDocumentListener(this);
		}
		// The projection viewer rebuilds its model after this listener returns.
		display.asyncExec(this::updatePreference);
	}

	@Override
	public void documentAboutToBeChanged(DocumentEvent event) {
		// nothing
	}

	@Override
	public void documentChanged(DocumentEvent event) {
		onDisplay(this::schedule);
	}

	private void onDisplay(Runnable action) {
		if (Display.getCurrent() == display) {
			action.run();
		} else if (!display.isDisposed()) {
			display.asyncExec(action);
		}
	}

	private void updatePreference() {
		if (disposed || document == null || viewer.getControl().isDisposed()) {
			return;
		}
		if (preferences.getBoolean(PreferenceConstants.CODE_FOLDING)) {
			viewer.enableProjection();
			schedule();
		} else {
			display.timerExec(-1, refresh);
			viewer.disableProjection();
			annotations = new HashMap<>();
		}
	}

	private void schedule() {
		if (disposed || document == null || !viewer.isProjectionMode()) {
			return;
		}
		display.timerExec(-1, refresh);
		display.timerExec(DELAY_MILLIS, refresh);
	}

	private void update() {
		if (disposed || document == null || !viewer.isProjectionMode() || viewer.getControl().isDisposed()) {
			return;
		}
		ProjectionAnnotationModel model = viewer.getProjectionAnnotationModel();
		if (model == null) {
			return;
		}
		List<Fold> folds;
		try {
			folds = find(document);
		} catch (BadLocationException e) {
			return;
		}
		Map<String, ProjectionAnnotation> previous = annotations;
		Map<String, ProjectionAnnotation> next = new HashMap<>();
		Map<ProjectionAnnotation, Position> added = new IdentityHashMap<>();
		List<ProjectionAnnotation> modified = new ArrayList<>();
		for (Fold fold : folds) {
			Position position = new FoldPosition(fold.start(), fold.end() - fold.start());
			ProjectionAnnotation existing = previous.remove(fold.key());
			if (existing != null && model.getPosition(existing) != null) {
				model.modifyAnnotationPosition(existing, position); // keeps the collapsed state
				modified.add(existing);
				next.put(fold.key(), existing);
			} else {
				ProjectionAnnotation annotation = new ProjectionAnnotation(false);
				added.put(annotation, position);
				next.put(fold.key(), annotation);
			}
		}
		ProjectionAnnotation[] removed = previous.values().toArray(new ProjectionAnnotation[0]);
		model.modifyAnnotations(removed, added, modified.toArray(new ProjectionAnnotation[0]));
		annotations = next;
	}

	/** Heading and fenced code folds, each identified by its kind, its text and how often it occurred before. */
	private static List<Fold> find(IDocument document) throws BadLocationException {
		int lines = document.getNumberOfLines();
		String[] text = new String[lines];
		int[] starts = new int[lines];
		int[] ends = new int[lines]; // end of the line without its delimiter
		for (int i = 0; i < lines; i++) {
			IRegion info = document.getLineInformation(i);
			starts[i] = info.getOffset();
			ends[i] = info.getOffset() + info.getLength();
			text[i] = document.get(info.getOffset(), info.getLength());
		}

		List<int[]> headings = new ArrayList<>(); // line, level
		List<Fold> folds = new ArrayList<>();
		Map<String, Integer> seen = new HashMap<>();
		char fenceChar = 0;
		int fenceLength = 0;
		int fenceLine = 0;
		for (int i = 0; i < lines; i++) {
			String line = text[i];
			if (fenceChar != 0) {
				if (closesFence(line, fenceChar, fenceLength)) {
					if (i > fenceLine) {
						folds.add(new Fold(key("code", line(text[fenceLine]), seen), starts[fenceLine], ends[i]));
					}
					fenceChar = 0;
				}
				continue;
			}
			Matcher open = FENCE_OPEN.matcher(line);
			if (open.matches() && !(open.group(1).charAt(0) == '`' && open.group(2).indexOf('`') >= 0)) {
				fenceChar = open.group(1).charAt(0);
				fenceLength = open.group(1).length();
				fenceLine = i;
				continue;
			}
			Matcher h = HEADING.matcher(line);
			if (h.matches()) {
				headings.add(new int[] { i, h.group(1).length() });
			}
		}
		if (fenceChar != 0 && lines - 1 > fenceLine) {
			folds.add(new Fold(key("code", line(text[fenceLine]), seen), starts[fenceLine], ends[lines - 1]));
		}
		for (int k = 0; k < headings.size(); k++) {
			int line = headings.get(k)[0];
			int level = headings.get(k)[1];
			int stop = lines - 1; // last line that belongs to the section
			for (int n = k + 1; n < headings.size(); n++) {
				if (headings.get(n)[1] <= level) {
					stop = headings.get(n)[0] - 1;
					break;
				}
			}
			while (stop > line && text[stop].isBlank()) {
				stop--;
			}
			if (stop > line) {
				folds.add(new Fold(key("h" + level, line(text[line]), seen), starts[line], ends[stop]));
			}
		}
		return folds;
	}

	private static String line(String text) {
		return text.strip();
	}

	private static String key(String kind, String text, Map<String, Integer> seen) {
		String base = kind + ":" + text;
		int n = seen.merge(base, 1, Integer::sum);
		return base + "#" + n;
	}

	private static boolean closesFence(String line, char fenceChar, int fenceLength) {
		int i = 0;
		while (i < line.length() && i < 3 && line.charAt(i) == ' ') {
			i++;
		}
		int run = 0;
		while (i + run < line.length() && line.charAt(i + run) == fenceChar) {
			run++;
		}
		return run >= fenceLength && line.substring(i + run).isBlank();
	}
}
