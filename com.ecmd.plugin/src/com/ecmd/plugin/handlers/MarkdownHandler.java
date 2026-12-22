package com.ecmd.plugin.handlers;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.handlers.HandlerUtil;

import com.ecmd.plugin.Commands;
import com.ecmd.plugin.editors.MarkdownEditor;

/** Handler of the EcMD commands (see plugin.xml): formatting shortcuts and switching between the two tabs. */
public class MarkdownHandler extends AbstractHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		IEditorPart part = HandlerUtil.getActiveEditor(event);
		if (!(part instanceof MarkdownEditor editor)) {
			return null;
		}
		switch (event.getCommand().getId()) {
		case Commands.TOGGLE_PREVIEW -> editor.togglePreview();
		case Commands.BOLD -> editor.wrapInSource("**", "**");
		case Commands.ITALIC -> editor.wrapInSource("*", "*");
		case Commands.CODE -> editor.wrapInSource("`", "`");
		case Commands.STRIKETHROUGH -> editor.wrapInSource("~~", "~~");
		case Commands.LINK -> editor.wrapInSource("[", "](https://)");
		default -> {
			// not ours
		}
		}
		return null;
	}
}
