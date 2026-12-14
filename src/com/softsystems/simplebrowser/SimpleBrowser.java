package com.softsystems.simplebrowser;

import bml.api.Bml;
import bml.api.Settings;
import bml.browser.Browser;
import bml.browser.BrowserProvider;

/**
 * Simple Browser's entry point for Framework: Browser. It offers one view, "Simple Browser", whose
 * content replaces Bitwig's side browser content while the user has it chosen (Settings > Mods >
 * Browser > Browser view). Bitwig's own browser stays built underneath, so its library, cue player
 * and insertion keep working for the panel helpers.
 */
public final class SimpleBrowser implements BrowserProvider {
    static final Bml.Mod MOD = Bml.mod("simple-browser");
    /** The mod's own small values (sidebar width, last node), in its data folder. */
    static final Settings SETTINGS = MOD.settings();

    @Override
    public void declare(Browser browser) {
        browser.view("simple", "Simple Browser").content(BrowserView::create);
        MOD.log("declared the Simple Browser view");
    }
}
