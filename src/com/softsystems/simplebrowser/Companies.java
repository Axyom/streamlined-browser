package com.softsystems.simplebrowser;

import java.util.ArrayList;
import java.util.List;

import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/**
 * Whether Plug-ins is grouped by company (off by default: by Instruments, Audio FX and Note FX), and
 * its checkbox in Settings > Mods > Browser, beside the framework's Browser view. Shared by every
 * Simple Browser; UI thread only.
 */
public final class Companies implements PreferenceProvider {
    private static final String KEY = "groupByCompany";
    private static final List<Runnable> LISTENERS = new ArrayList<>();

    @Override
    public void declare(Preferences preferences) {
        // The same IDs as Framework: Browser's own section, so the checkbox joins it.
        Section browser = preferences.section(preferences.page("mods", "Mods"), "browser-framework", "Browser");
        preferences.checkbox("group_by_company", "Streamlined Browser: group plug-ins by company")
                   .in(browser)
                   .value(Companies::shown, Companies::show);
    }

    static boolean shown() {
        return SimpleBrowser.SETTINGS.getBoolean(KEY, false);
    }

    /** Saves the choice and tells every open Simple Browser. */
    static void show(boolean on) {
        if (on == shown()) return;
        SimpleBrowser.SETTINGS.putBoolean(KEY, on);
        for (Runnable r : List.copyOf(LISTENERS)) r.run();
    }

    static void listen(Runnable r) {
        LISTENERS.add(r);
    }

    static void unlisten(Runnable r) {
        LISTENERS.remove(r);
    }
}
