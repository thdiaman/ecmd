package com.ecmd.plugin.preview;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.core.runtime.IPath;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.swt.SWT;
import org.eclipse.swt.SWTError;
import org.eclipse.swt.SWTException;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.browser.LocationAdapter;
import org.eclipse.swt.browser.LocationEvent;
import org.eclipse.swt.browser.ProgressAdapter;
import org.eclipse.swt.browser.ProgressEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.program.Program;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.PlatformUI;

import com.ecmd.plugin.Activator;
import com.ecmd.plugin.editors.MarkdownEditor;
import com.ecmd.plugin.preferences.PreferenceConstants;

/**
 * The "Preview" page of {@link MarkdownEditor}: the rendered document in an SWT {@link Browser}. The page is
 * rendered from the editor's document (unsaved changes included) every time it is shown, and again shortly after
 * every edit while it is visible. Links never navigate inside the preview: web links open in the system
 * browser, links to local files open in Eclipse.
 */
public final class PreviewPage {

	private static final int REFRESH_DELAY_MILLIS = 350;
	private static final AtomicInteger COUNTER = new AtomicInteger();
	private static boolean purged;

	private final MarkdownEditor editor;
	private final Composite holder;
	private final Display display;
	private final String pageName = "preview-" + ProcessHandle.current().pid() + "-" + COUNTER.incrementAndGet() + ".html";
	private final Runnable refresh = this::render;
	private final IDocumentListener documentListener = new IDocumentListener() {
		@Override
		public void documentAboutToBeChanged(DocumentEvent event) {
			// nothing
		}

		@Override
		public void documentChanged(DocumentEvent event) {
			if (visible && !display.isDisposed()) {
				display.timerExec(-1, refresh);
				display.timerExec(REFRESH_DELAY_MILLIS, refresh);
			}
		}
	};

	private Browser browser;
	private Composite fallback;
	private Label fallbackMessage;
	private boolean browserFailed;
	private boolean visible;
	private boolean everLoaded;
	private IDocument document;
	private Path pageFile;
	private int loads;
	private double scrollToRestore = -1;
	private Color background;
	private boolean disposed;

	public PreviewPage(Composite parent, MarkdownEditor editor) {
		this.editor = editor;
		this.display = parent.getDisplay();
		holder = new Composite(parent, SWT.NONE);
		holder.setLayout(new FillLayout());
		holder.addDisposeListener(e -> dispose());
	}

	public Control getControl() {
		return holder;
	}

	/** The page became visible: show the current text of the editor. */
	public void show() {
		if (disposed) {
			return;
		}
		visible = true;
		attach();
		ensureBrowser();
		render();
		display.asyncExec(() -> {
			if (!disposed && visible && browser != null && !browser.isDisposed()) {
				browser.setFocus();
			}
		});
	}

	/** The page is hidden: stop watching the document (nothing is rendered in the background). */
	public void hide() {
		visible = false;
		display.timerExec(-1, refresh);
		detach();
	}

	public void dispose() {
		if (disposed) {
			return;
		}
		disposed = true;
		visible = false;
		if (!display.isDisposed()) {
			display.timerExec(-1, refresh);
		}
		detach();
		if (background != null && !background.isDisposed()) {
			background.dispose();
		}
		deletePageFile();
	}

	// ---------------------------------------------------------------- document

	private void attach() {
		IDocument current = editor.getSourceEditor().getDocument();
		if (current != document) {
			detach();
			document = current;
			if (document != null) {
				document.addDocumentListener(documentListener);
			}
		}
	}

	private void detach() {
		if (document != null) {
			document.removeDocumentListener(documentListener);
			document = null;
		}
	}

	// ---------------------------------------------------------------- rendering

	private void render() {
		if (disposed || !visible || holder.isDisposed()) {
			return;
		}
		attach();
		ensureBrowser();
		String text = document == null ? "" : document.get();
		IPreferenceStore store = Activator.getDefault().getPreferenceStore();
		PreviewColors colors = colors(store);
		applyBackground(colors);
		String html;
		try {
			UrlResolver resolver = new UrlResolver(editor.getBaseFolderUri(), editor.getProjectFolderUri());
			html = MarkdownRenderer.renderPage(text, resolver, colors, store.getInt(PreferenceConstants.PREVIEW_FONT_SIZE));
		} catch (RuntimeException e) {
			Activator.log("Cannot render the Markdown preview", e);
			html = errorPage(e, colors);
		}
		if (browser == null || browser.isDisposed()) {
			showFallback(html);
			return;
		}
		try {
			if (pageFile == null) {
				pageFile = stateDirectory().resolve(pageName);
			}
			Files.writeString(pageFile, html, StandardCharsets.UTF_8);
		} catch (IOException e) {
			Activator.log("Cannot write the Markdown preview page", e);
			editor.showStatus("Cannot write the preview page: " + e.getMessage(), true);
			return;
		}
		if (everLoaded) {
			scrollToRestore = currentScroll();
		}
		everLoaded = true;
		// a changing query forces a real reload even when only the fragment would differ
		browser.setUrl(pageFile.toUri().toString() + "?r=" + (++loads));
	}

	private PreviewColors colors(IPreferenceStore store) {
		String theme = store.getString(PreferenceConstants.PREVIEW_THEME);
		if (PreferenceConstants.THEME_LIGHT.equals(theme)) {
			return PreviewColors.lightTheme();
		}
		if (PreferenceConstants.THEME_DARK.equals(theme)) {
			return PreviewColors.darkTheme();
		}
		return PreviewColors.of(editor.getSourceEditor().getBackgroundRgb(), editor.getSourceEditor().getForegroundRgb());
	}

	private void applyBackground(PreviewColors colors) {
		int rgb = Integer.parseInt(colors.bg().substring(1), 16);
		Color old = background;
		background = new Color(display, new RGB((rgb >> 16) & 0xff, (rgb >> 8) & 0xff, rgb & 0xff));
		holder.setBackground(background);
		if (fallback != null && !fallback.isDisposed()) {
			fallback.setBackground(background);
		}
		if (old != null && !old.isDisposed()) {
			old.dispose();
		}
	}

	private double currentScroll() {
		try {
			Object y = browser.evaluate("return window.pageYOffset;");
			return y instanceof Number n ? n.doubleValue() : -1;
		} catch (SWTException | IllegalStateException e) {
			return -1;
		}
	}

	private static String errorPage(Exception e, PreviewColors colors) {
		String message = String.valueOf(e).replace("&", "&amp;").replace("<", "&lt;");
		return "<!DOCTYPE html><meta charset=\"utf-8\"><body style=\"font-family:sans-serif;background:" + colors.bg()
				+ ";color:" + colors.fg() + ";margin:2em\"><h2>The preview could not be rendered</h2><pre>" + message
				+ "</pre>";
	}

	// ---------------------------------------------------------------- browser

	private void ensureBrowser() {
		if (browser != null || browserFailed || holder.isDisposed()) {
			return;
		}
		try {
			browser = new Browser(holder, SWT.NONE);
		} catch (SWTError | SWTException e) {
			browserFailed = true;
			Activator.log("The SWT Browser is not available", e);
			createFallback(e.getMessage());
			return;
		}
		browser.addLocationListener(new LocationAdapter() {
			@Override
			public void changing(LocationEvent event) {
				navigate(event);
			}
		});
		browser.addProgressListener(new ProgressAdapter() {
			@Override
			public void completed(ProgressEvent event) {
				restoreScroll();
			}
		});
		// Ctrl+click, middle-click or target="_blank": never open a window inside Eclipse
		browser.addOpenWindowListener(event -> {
			Shell shell = new Shell(display, SWT.NO_TRIM);
			Browser helper = new Browser(shell, SWT.NONE);
			helper.addLocationListener(new LocationAdapter() {
				@Override
				public void changing(LocationEvent e) {
					if (e.location == null || e.location.isEmpty() || e.location.startsWith("about:")) {
						return;
					}
					e.doit = false;
					openLink(e.location);
					display.asyncExec(() -> {
						if (!shell.isDisposed()) {
							shell.dispose();
						}
					});
				}
			});
			display.timerExec(5000, () -> {
				if (!shell.isDisposed()) {
					shell.dispose();
				}
			});
			event.browser = helper;
		});
		holder.layout(true);
	}

	private void navigate(LocationEvent event) {
		String location = event.location;
		if (location == null || location.isEmpty() || location.startsWith("about:") || location.startsWith("data:")) {
			return;
		}
		if (location.contains(pageName)) {
			return; // our own page, also with a #fragment
		}
		event.doit = false;
		openLink(location);
	}

	private void restoreScroll() {
		if (scrollToRestore > 0 && browser != null && !browser.isDisposed()) {
			double y = scrollToRestore;
			scrollToRestore = -1;
			try {
				browser.execute("window.scrollTo(0, " + y + ");");
			} catch (SWTException e) {
				// restoring the scroll position is a nicety only
			}
		}
	}

	/** Web links go to the system browser, links to local files open in Eclipse. */
	private void openLink(String location) {
		if (UrlResolver.isExternal(location)) {
			openExternally(location);
		} else if (location.startsWith("file:")) {
			try {
				editor.openLocalFile(new URI(location));
			} catch (java.net.URISyntaxException e) {
				editor.showStatus("Cannot open " + location, true);
			}
		}
	}

	private void openExternally(String location) {
		try {
			if (location.regionMatches(true, 0, "mailto:", 0, 7)) {
				Program.launch(location);
			} else {
				PlatformUI.getWorkbench().getBrowserSupport().getExternalBrowser().openURL(new java.net.URL(location));
			}
		} catch (Exception e) {
			if (!Program.launch(location)) {
				editor.showStatus("Cannot open " + location + ": " + e.getMessage(), true);
			}
		}
	}

	// ---------------------------------------------------------------- no browser available

	private void createFallback(String reason) {
		fallback = new Composite(holder, SWT.NONE);
		fallback.setLayout(new GridLayout(1, false));
		fallbackMessage = new Label(fallback, SWT.WRAP);
		fallbackMessage.setText("The preview needs the SWT Browser, which is not available in this Eclipse"
				+ (reason == null ? "." : " (" + reason + ").")
				+ "\nOn Linux install WebKitGTK; on Windows the Microsoft Edge WebView2 runtime is needed."
				+ "\nUntil then the rendered page can be opened in your system browser.");
		fallbackMessage.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		Button open = new Button(fallback, SWT.PUSH);
		open.setText("Open the rendered page in the system browser");
		open.addListener(SWT.Selection, e -> {
			if (pageFile != null && Program.launch(pageFile.toUri().toString())) {
				return;
			}
			editor.showStatus("Cannot open the rendered page in the system browser.", true);
		});
		holder.layout(true);
	}

	/** Without a browser the page is only written to a file for the button of the fallback. */
	private void showFallback(String html) {
		try {
			if (pageFile == null) {
				pageFile = stateDirectory().resolve(pageName);
			}
			Files.writeString(pageFile, html, StandardCharsets.UTF_8);
		} catch (IOException e) {
			Activator.log("Cannot write the Markdown preview page", e);
		}
	}

	// ---------------------------------------------------------------- temp files

	private static Path stateDirectory() throws IOException {
		IPath state = Activator.getDefault().getStateLocation().append("preview");
		Path dir = state.toFile().toPath();
		Files.createDirectories(dir);
		if (!purged) {
			purged = true; // pages of earlier sessions are no longer needed
			try (var files = Files.list(dir)) {
				files.filter(p -> p.getFileName().toString().startsWith("preview-")).forEach(p -> {
					try {
						Files.deleteIfExists(p);
					} catch (IOException e) {
						// still in use by another Eclipse: leave it
					}
				});
			}
		}
		return dir;
	}

	private void deletePageFile() {
		if (pageFile != null) {
			try {
				Files.deleteIfExists(pageFile);
			} catch (IOException e) {
				// removed with the next session
			}
			pageFile = null;
		}
	}
}
