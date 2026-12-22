package com.ecmd.plugin;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.osgi.framework.BundleContext;

/** Plug-in life-cycle class of EcMD. */
public class Activator extends AbstractUIPlugin {

	public static final String PLUGIN_ID = "com.ecmd.plugin";

	private static Activator plugin;

	@Override
	public void start(BundleContext context) throws Exception {
		super.start(context);
		plugin = this;
	}

	@Override
	public void stop(BundleContext context) throws Exception {
		plugin = null;
		super.stop(context);
	}

	public static Activator getDefault() {
		return plugin;
	}

	public static void log(String message, Throwable error) {
		log(IStatus.ERROR, message, error);
	}

	public static void log(int severity, String message, Throwable error) {
		Activator a = plugin;
		if (a != null) {
			a.getLog().log(new Status(severity, PLUGIN_ID, message, error));
		}
	}
}
