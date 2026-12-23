package com.ecmd.plugin.preferences;

import org.eclipse.core.runtime.preferences.AbstractPreferenceInitializer;
import org.eclipse.jface.preference.IPreferenceStore;

import com.ecmd.plugin.Activator;

public class PreferenceInitializer extends AbstractPreferenceInitializer {

	@Override
	public void initializeDefaultPreferences() {
		IPreferenceStore store = Activator.getDefault().getPreferenceStore();
		store.setDefault(PreferenceConstants.PREVIEW_THEME, PreferenceConstants.THEME_AUTO);
		store.setDefault(PreferenceConstants.PREVIEW_FONT_SIZE, 15);
		store.setDefault(PreferenceConstants.SOURCE_COLORS, PreferenceConstants.SOURCE_MINIMAL);
		store.setDefault(PreferenceConstants.CODE_FOLDING, true);
		store.setDefault(PreferenceConstants.WORD_WRAP, true);
	}
}
