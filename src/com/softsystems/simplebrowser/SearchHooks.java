package com.softsystems.simplebrowser;

import bitwig.obf.cDH; // a browser, side or pop-up (6.1.4: cCk)
import bitwig.obf.cGR; // a browser's search field (6.1.4: cFt)
import bml.api.At;
import bml.api.Hook;
import bml.api.This;
import bml.browser.ViewSearch;

/**
 * Bitwig's own "Focus Browser Search Field" action (Settings > Shortcuts) runs {@code cDH.yAy()},
 * which focuses Bitwig's search field. While the Simple Browser shows, that field is hidden under
 * the view, so the action would do nothing visible: these hooks focus the view's own field instead
 * (Framework: Browser's ViewSearch). Anywhere else, Bitwig's field is focused as before.
 */
public final class SearchHooks {
    /** The browser whose action is running, for the call below (UI thread). */
    private static final ThreadLocal<cDH> BROWSER = new ThreadLocal<>();

    private SearchHooks() {
    }

    @Hook(target = cDH.class, method = "yAy", at = At.ENTRY, id = "note-search-browser")
    public static void focusSearchStarts(@This cDH browser) {
        BROWSER.set(browser);
    }

    /** Instead of focusing Bitwig's field: the view's field when the view shows, else Bitwig's. */
    @Hook(target = cDH.class, method = "yAy", at = At.REPLACE_CALL, callOwner = cGR.class, call = "jj_",
          occurrence = 1, id = "focus-view-search")
    public static void focusSearch(cGR field) {
        cDH browser = BROWSER.get();
        BROWSER.remove();
        try {
            if (browser != null && ViewSearch.focus(browser)) return;
        } catch (Throwable t) {
            SimpleBrowser.MOD.log("focusing the Streamlined Browser's search field failed", t);
        }
        field.jj_();
    }
}
