package com.ecmd.plugin.preferences;

import org.eclipse.jface.preference.BooleanFieldEditor;
import org.eclipse.jface.preference.ComboFieldEditor;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.preference.IntegerFieldEditor;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import com.ecmd.plugin.Activator;

/** Window &gt; Preferences &gt; EcMD. Changes apply to editors opened afterwards (the preview theme applies at once). */
public class EcMDPreferencePage extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {

	public EcMDPreferencePage() {
		super(GRID);
	}

	@Override
	public void init(IWorkbench workbench) {
		setPreferenceStore(Activator.getDefault().getPreferenceStore());
		setDescription("Markdown editor and preview. Preview and folding changes are applied when the editor is next shown or opened.");
	}

	@Override
	protected void createFieldEditors() {
		addField(new ComboFieldEditor(PreferenceConstants.PREVIEW_THEME, "Preview colours:",
				new String[][] { { "Follow the editor (light or dark)", PreferenceConstants.THEME_AUTO },
						{ "Always light", PreferenceConstants.THEME_LIGHT }, { "Always dark", PreferenceConstants.THEME_DARK } },
				getFieldEditorParent()));
		IntegerFieldEditor size = new IntegerFieldEditor(PreferenceConstants.PREVIEW_FONT_SIZE,
				"Preview font size (px):", getFieldEditorParent(), 2);
		size.setValidRange(10, 32);
		addField(size);
		addField(new BooleanFieldEditor(PreferenceConstants.CODE_FOLDING, "Fold headings and code blocks in the source",
				getFieldEditorParent()));
		addField(new BooleanFieldEditor(PreferenceConstants.WORD_WRAP, "Wrap long lines in the source",
				getFieldEditorParent()));
	}
}
