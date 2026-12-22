package com.ecmd.plugin.editors;

import org.eclipse.jface.action.ICoolBarManager;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IStatusLineManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.editors.text.TextEditorActionContributor;
import org.eclipse.ui.part.MultiPageEditorActionBarContributor;

/**
 * Connects the Edit menu (undo, redo, cut, copy, paste, find, ...), the status line and the toolbar items of a
 * text editor to the Markdown Source page, as the standard text editor contributor does for a plain editor.
 */
public class MarkdownEditorContributor extends MultiPageEditorActionBarContributor {

	private final TextEditorActionContributor text = new TextEditorActionContributor();

	@Override
	public void init(IActionBars bars, IWorkbenchPage page) {
		super.init(bars, page);
		text.init(bars, page);
	}

	@Override
	public void contributeToMenu(IMenuManager menu) {
		super.contributeToMenu(menu);
		text.contributeToMenu(menu);
	}

	@Override
	public void contributeToToolBar(IToolBarManager toolBarManager) {
		super.contributeToToolBar(toolBarManager);
		text.contributeToToolBar(toolBarManager);
	}

	@Override
	public void contributeToCoolBar(ICoolBarManager coolBarManager) {
		super.contributeToCoolBar(coolBarManager);
		text.contributeToCoolBar(coolBarManager);
	}

	@Override
	public void contributeToStatusLine(IStatusLineManager statusLineManager) {
		super.contributeToStatusLine(statusLineManager);
		text.contributeToStatusLine(statusLineManager);
	}

	/** Called when the editor is activated and whenever its page changes (with null for the Preview page). */
	@Override
	public void setActivePage(IEditorPart activeEditor) {
		// The preview page has no text editor: the text actions are then switched off.
		text.setActiveEditor(activeEditor instanceof MarkdownSourceEditor ? activeEditor : null);
		IActionBars bars = getActionBars();
		if (bars != null) {
			bars.updateActionBars();
		}
	}

	@Override
	public void dispose() {
		text.dispose();
		super.dispose();
	}
}
