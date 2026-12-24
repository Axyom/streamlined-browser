package com.softsystems.simplebrowser;

import bitwig.obf.dXL; // a box: a row or a column (6.1.4: dWb)
import bitwig.obf.doV; // a padded container (6.1.4: dnF)
import bitwig.obf.eeo; // a text buffer's change listener (6.1.4: ecM)
import bitwig.obf.eey; // a one-line text editor (6.1.4: ecV)
import bitwig.obf.edI; // a text editor's buffer (6.1.4: ecg)
import bitwig.obf.eqr; // a key press (6.1.4: eoR)
import bml.browser.Panel;
import com.bitwig.base.geom.Dr3; // an axis (6.1.4: IBe)

/**
 * The view's content: a search field above the browser widget, in a column of our own.
 *
 * Keys: Bitwig gives a key to the focused widget, then to its parent, and up, until one uses it.
 * So while the search field has the focus, the keys it doesn't use (the arrows, Enter, Escape)
 * reach this column, which hands them to the list: type, then ↓ and Enter, without the mouse.
 * While the list has the focus (after a click in it), it takes its keys itself.
 */
final class BrowserView extends dXL {
    private static final int SEARCH_PAD = 6;

    private final edI text = new edI(64); // the search field's text
    private BrowserWidget browser;

    private BrowserView() {
        super();
        MgQ(Dr3.Gef); // vertical (6.1.4: FzB(IBe.MRY))
        I_();
    }

    /** Framework: Browser's ContentFactory. */
    static Object create(Panel panel) {
        BrowserView view = new BrowserView();
        view.build(panel);
        return view;
    }

    private void build(Panel panel) {
        browser = BrowserWidget.create(panel);
        eey field = eey.Anf(text); // a one-line editor on the buffer (6.1.4: ecV.hUR(ecg))
        IvP(doV.beI(field, SEARCH_PAD, SEARCH_PAD, SEARCH_PAD, SEARCH_PAD)); // padded: left, right, top, bottom
        beI(browser, 1F); // the browser takes the rest of the height
        text.beI(new eeo() { // each change of the text
            @Override
            public void beI(int offset, int length) { // inserted
                changed();
            }

            @Override
            public void Gef(int offset, int length) { // removed
                changed();
            }

            @Override
            public void sCA(int offset, int length) { // replaced
                changed();
            }
        });
        browser.onClearSearch(() -> text.beI("")); // Escape in the list clears the field too
        panel.searchField(field); // Bitwig's "focus the browser search" now focuses this field
    }

    private void changed() {
        try {
            browser.search(text.unz());
        } catch (Throwable t) {
            SimpleBrowser.MOD.log("searching failed", t);
        }
    }

    /** A key the focused search field (or the list) didn't use. */
    @Override
    public boolean Gef(eqr key) {
        try {
            if (browser != null && browser.key(key, true)) return true;
        } catch (Throwable t) {
            SimpleBrowser.MOD.log("handling a key failed", t);
        }
        return super.Gef(key);
    }
}
