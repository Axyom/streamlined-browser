package com.softsystems.simplebrowser;

import bitwig.obf.cDu; // a browser, side or pop-up (6.1.4: cCk)
import bitwig.obf.cGF; // a browser's search field (6.1.4: cFt)
import bml.api.At;
import bml.api.Hook;
import bml.api.This;
import bml.browser.ViewSearch;

/**
 * Bitwig's own "Focus Browser Search Field" action (Settings > Shortcuts) runs {@code cDu.cGX()},
 * which focuses Bitwig's search field. While the Simple Browser shows, that field is hidden under
 * the view, so the action would do nothing visible: these hooks focus the view's own field instead
 * (Framework: Browser's ViewSearch). Anywhere else, Bitwig's field is focused as before.
 */
public final class SearchHooks {
    /** The browser whose action is running, for the call below (UI thread). */
    private static final ThreadLocal<cDu> BROWSER = new ThreadLocal<>();

    private SearchHooks() {
    }

    @Hook(target = cDu.class, method = "cGX", at = At.ENTRY, id = "note-search-browser")
    public static void focusSearchStarts(@This cDu browser) {
        BROWSER.set(browser);
    }

    /** Instead of focusing Bitwig's field: the view's field when the view shows, else Bitwig's. */
    @Hook(target = cDu.class, method = "cGX", at = At.REPLACE_CALL, callOwner = cGF.class, call = "ji_",
          occurrence = 1, id = "focus-view-search")
    public static void focusSearch(cGF field) {
        cDu browser = BROWSER.get();
        BROWSER.remove();
        try {
            if (browser != null && ViewSearch.focus(browser)) return;
        } catch (Throwable t) {
            SimpleBrowser.MOD.log("focusing the Simple Browser's search field failed", t);
        }
        field.ji_();
    }
}
