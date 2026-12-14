package com.softsystems.simplebrowser;

import bitwig.obf.dXW; // a box: a row or a column (6.1.4: dWb)
import bitwig.obf.doR; // a padded container (6.1.4: dnF)
import bitwig.obf.eeH; // a text buffer's change listener (6.1.4: ecM)
import bitwig.obf.eeP; // a one-line text editor (6.1.4: ecV)
import bitwig.obf.eea; // a text editor's buffer (6.1.4: ecg)
import bitwig.obf.eqG; // a key press (6.1.4: eoR)
import bml.browser.Panel;
import com.bitwig.base.geom.hGj; // an axis (6.1.4: IBe)

/**
 * The view's content: a search field above the browser widget, in a column of our own.
 *
 * Keys: Bitwig gives a key to the focused widget, then to its parent, and up, until one uses it.
 * So while the search field has the focus, the keys it doesn't use (the arrows, Enter, Escape)
 * reach this column, which hands them to the list: type, then ↓ and Enter, without the mouse.
 * While the list has the focus (after a click in it), it takes its keys itself.
 */
final class BrowserView extends dXW {
    private static final int SEARCH_PAD = 6;

    private final eea text = new eea(64); // the search field's text
    private BrowserWidget browser;

    private BrowserView() {
        super();
        upb(hGj.PDZ); // vertical (6.1.4: FzB(IBe.MRY))
        H_();
    }

    /** Framework: Browser's ContentFactory. */
    static Object create(Panel panel) {
        BrowserView view = new BrowserView();
        view.build(panel);
        return view;
    }

    private void build(Panel panel) {
        browser = BrowserWidget.create(panel);
        eeP field = eeP.t3(text); // a one-line editor on the buffer (6.1.4: ecV.hUR(ecg))
        gs(doR.sxw(field, SEARCH_PAD, SEARCH_PAD, SEARCH_PAD, SEARCH_PAD)); // padded: left, right, top, bottom
        sxw(browser, 1F); // the browser takes the rest of the height
        text.sxw(new eeH() { // each change of the text
            @Override
            public void sxw(int offset, int length) { // inserted
                changed();
            }

            @Override
            public void PDZ(int offset, int length) { // removed
                changed();
            }

            @Override
            public void oUy(int offset, int length) { // replaced
                changed();
            }
        });
        browser.onClearSearch(() -> text.sxw("")); // Escape in the list clears the field too
        panel.searchField(field); // Bitwig's "focus the browser search" now focuses this field
    }

    private void changed() {
        try {
            browser.search(text.cyM());
        } catch (Throwable t) {
            SimpleBrowser.MOD.log("searching failed", t);
        }
    }

    /** A key the focused search field (or the list) didn't use. */
    @Override
    public boolean PDZ(eqG key) {
        try {
            if (browser != null && browser.key(key, true)) return true;
        } catch (Throwable t) {
            SimpleBrowser.MOD.log("handling a key failed", t);
        }
        return super.PDZ(key);
    }
}
