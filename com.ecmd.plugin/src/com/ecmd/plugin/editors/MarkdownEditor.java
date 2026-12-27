package com.ecmd.plugin.editors;

import java.io.File;
import java.net.URI;
import java.net.URISyntaxException;

import org.eclipse.core.filesystem.EFS;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.URIUtil;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IStatusLineManager;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.swt.SWT;
import org.eclipse.swt.program.Program;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.ui.IURIEditorInput;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.contexts.IContextService;
import org.eclipse.ui.ide.IGotoMarker;
import org.eclipse.ui.part.MultiPageEditorPart;
import org.eclipse.ui.texteditor.IDocumentProvider;
import org.eclipse.ui.texteditor.ITextEditor;

import com.ecmd.plugin.Activator;
import com.ecmd.plugin.preview.PreviewPage;

/**
 * The EcMD Markdown editor: a multi-page editor with the two tabs <b>Markdown Source</b> and <b>Preview</b> along
 * its bottom edge. Editing, undo/redo, saving and Save As all happen in the source page; the preview page renders
 * the same (possibly unsaved) document.
 */
public class MarkdownEditor extends MultiPageEditorPart implements IGotoMarker, ITextEditor {

	public static final String ID = "com.ecmd.plugin.editors.MarkdownEditor";

	/** Key binding context declared in plugin.xml: active while this editor is the active part. */
	public static final String CONTEXT_ID = "com.ecmd.plugin.contexts.markdown";

	public static final int SOURCE_PAGE = 0;
	public static final int PREVIEW_PAGE = 1;

	private MarkdownSourceEditor source;
	private PreviewPage preview;

	/** The tabs always sit at the bottom, whatever the workbench preference for multi-page tabs says. */
	@Override
	protected int getTabStyle() {
		return SWT.BOTTOM;
	}

	/**
	 * Answers {@link ITextEditor} with the source editor on <b>every</b> page. {@link MultiPageEditorPart} only does
	 * that while the source page is selected. Tools that follow "the current text editor" ask the part for it
	 * whenever it is activated (for example the GitHub Copilot plug-in, which then sends Tab to that editor). If the
	 * editor was activated while the Preview was showing, they would not register it and keep pointing at the
	 * previously active editor, so that Tab no longer accepts a suggestion after switching back to the source.
	 */
	@Override
	public <T> T getAdapter(Class<T> adapter) {
		if (adapter == ITextEditor.class && source != null) {
			return adapter.cast(source);
		}
		return super.getAdapter(adapter);
	}

	@Override
	public void createPartControl(Composite parent) {
		super.createPartControl(parent);
		// key bindings that must work on both tabs (the source tab has its own, nested context)
		IContextService contexts = getSite().getService(IContextService.class);
		if (contexts != null) {
			contexts.activateContext(CONTEXT_ID);
		}
	}

	@Override
	protected void createPages() {
		try {
			source = new MarkdownSourceEditor();
			int sourceIndex = addPage(source, getEditorInput());
			setPageText(sourceIndex, "Markdown Source");
			source.addPropertyListener((part, property) -> {
				if (property == PROP_INPUT) {
					inputChanged();
				}
			});
		} catch (PartInitException e) {
			Activator.log("Cannot create the Markdown source page", e);
			ErrorDialog.openError(getSite().getShell(), "EcMD", "Cannot open the Markdown source.", e.getStatus());
			return;
		}
		preview = new PreviewPage(getContainer(), this);
		int previewIndex = addPage(preview.getControl());
		setPageText(previewIndex, "Preview");
		updateTitle();
	}

	@Override
	protected void pageChange(int newPageIndex) {
		super.pageChange(newPageIndex);
		if (preview == null) {
			return;
		}
		if (newPageIndex == PREVIEW_PAGE) {
			preview.show();
		} else {
			preview.hide();
		}
	}

	// ---------------------------------------------------------------- saving

	@Override
	public void doSave(IProgressMonitor monitor) {
		source.doSave(monitor);
	}

	@Override
	public void doSaveAs() {
		source.doSaveAs();
		inputChanged();
	}

	@Override
	public boolean isSaveAsAllowed() {
		return source == null || source.isSaveAsAllowed();
	}

	/** The source page got another input (Save As, rename or move): follow it. */
	private void inputChanged() {
		IEditorInput input = source.getEditorInput();
		if (input != null && input != getEditorInput()) {
			setInputWithNotify(input);
		}
		updateTitle();
	}

	private void updateTitle() {
		IEditorInput input = getEditorInput();
		if (input != null) {
			setPartName(input.getName());
			setTitleToolTip(input.getToolTipText());
		}
	}

	@Override
	public void gotoMarker(IMarker marker) {
		setActivePage(SOURCE_PAGE);
		IDE.gotoMarker(source, marker);
	}

	@Override
	public void dispose() {
		if (preview != null) {
			preview.dispose();
			preview = null;
		}
		super.dispose();
	}

	// ---------------------------------------------------------------- for the preview, handlers and contributor

	public MarkdownSourceEditor getSourceEditor() {
		return source;
	}

	// ---------------------------------------------------------------- ITextEditor, delegating to the source page
	//
	// The editor is an ITextEditor itself, not only through getAdapter. Tools that follow the user's current file and
	// selection (for example the Claude Code plug-in's selection tracker and its "current selection" and "open file at
	// line" tools) check "part instanceof ITextEditor" on the workbench part, and a multi-page editor otherwise never
	// passes that check, so they cannot see which file is open or what is selected.

	@Override
	public IDocumentProvider getDocumentProvider() {
		return source == null ? null : source.getDocumentProvider();
	}

	@Override
	public void close(boolean save) {
		// like AbstractTextEditor: closing is done after the current event
		getSite().getShell().getDisplay().asyncExec(() -> getSite().getPage().closeEditor(this, save));
	}

	@Override
	public boolean isEditable() {
		return source != null && source.isEditable();
	}

	@Override
	public void doRevertToSaved() {
		if (source != null) {
			source.doRevertToSaved();
		}
	}

	@Override
	public void setAction(String actionID, IAction action) {
		if (source != null) {
			source.setAction(actionID, action);
		}
	}

	@Override
	public IAction getAction(String actionId) {
		return source == null ? null : source.getAction(actionId);
	}

	@Override
	public void setActionActivationCode(String actionId, char activationCharacter, int activationKeyCode,
			int activationStateMask) {
		if (source != null) {
			source.setActionActivationCode(actionId, activationCharacter, activationKeyCode, activationStateMask);
		}
	}

	@Override
	public void removeActionActivationCode(String actionId) {
		if (source != null) {
			source.removeActionActivationCode(actionId);
		}
	}

	@Override
	public boolean showsHighlightRangeOnly() {
		return source != null && source.showsHighlightRangeOnly();
	}

	@Override
	public void showHighlightRangeOnly(boolean showHighlightRangeOnly) {
		if (source != null) {
			source.showHighlightRangeOnly(showHighlightRangeOnly);
		}
	}

	@Override
	public void setHighlightRange(int offset, int length, boolean moveCursor) {
		if (source != null) {
			source.setHighlightRange(offset, length, moveCursor);
		}
	}

	@Override
	public IRegion getHighlightRange() {
		return source == null ? null : source.getHighlightRange();
	}

	@Override
	public void resetHighlightRange() {
		if (source != null) {
			source.resetHighlightRange();
		}
	}

	/** The selection of the multi-page editor, which is the source page's text selection while that page is shown. */
	@Override
	public ISelectionProvider getSelectionProvider() {
		return getSite().getSelectionProvider();
	}

	/** Shows the source page and selects the range there. */
	@Override
	public void selectAndReveal(int offset, int length) {
		if (source != null) {
			setActivePage(SOURCE_PAGE);
			source.selectAndReveal(offset, length);
		}
	}

	/** Wraps the selection of the source page in markup, when the source page is the active one. */
	public void wrapInSource(String prefix, String suffix) {
		if (source != null && getActivePage() == SOURCE_PAGE) {
			source.wrapSelection(prefix, suffix);
		}
	}

	/** Switches between the Markdown Source and the Preview tab. */
	public void togglePreview() {
		setActivePage(getActivePage() == PREVIEW_PAGE ? SOURCE_PAGE : PREVIEW_PAGE);
	}


	/** The folder of the document, as a URI, or null if the document is not a local file. */
	public URI getBaseFolderUri() {
		File file = getLocalFile();
		return file == null || file.getParentFile() == null ? null : file.getParentFile().toURI();
	}

	/** The project folder (what "/image.png" refers to), or null outside the workspace. */
	public URI getProjectFolderUri() {
		if (getEditorInput() instanceof IFileEditorInput input) {
			IPath location = input.getFile().getProject().getLocation();
			if (location != null) {
				return location.toFile().toURI();
			}
		}
		return null;
	}

	private File getLocalFile() {
		IEditorInput input = getEditorInput();
		if (input instanceof IFileEditorInput fileInput) {
			IPath location = fileInput.getFile().getLocation();
			return location == null ? null : location.toFile();
		}
		if (input instanceof IURIEditorInput uriInput) {
			return URIUtil.toFile(uriInput.getURI());
		}
		return null;
	}

	/** Opens a file linked from the document: in Eclipse (workspace file or not), or with the system program. */
	public void openLocalFile(URI uri) {
		try {
			File file = new File(new URI(uri.getScheme(), uri.getAuthority(), uri.getPath(), null, null));
			if (!file.exists()) {
				showStatus("The linked file does not exist: " + file, true);
				return;
			}
			if (file.isDirectory()) {
				Program.launch(file.getAbsolutePath());
				return;
			}
			IFile[] inWorkspace = ResourcesPlugin.getWorkspace().getRoot().findFilesForLocationURI(file.toURI());
			if (inWorkspace.length > 0) {
				IDE.openEditor(getSite().getPage(), inWorkspace[0]);
			} else {
				IDE.openEditorOnFileStore(getSite().getPage(), EFS.getLocalFileSystem().getStore(file.toURI()));
			}
		} catch (URISyntaxException | IllegalArgumentException | CoreException e) {
			Activator.log("Cannot open " + uri, e);
			showStatus("Cannot open " + uri + ": " + e.getMessage(), true);
		}
	}

	/** Shows a message in the status line of the editor. */
	public void showStatus(String message, boolean error) {
		if (getEditorSite() == null) {
			return;
		}
		IStatusLineManager status = getEditorSite().getActionBars().getStatusLineManager();
		if (error) {
			status.setErrorMessage(message);
		} else {
			status.setErrorMessage(null);
			status.setMessage(message);
		}
	}
}
