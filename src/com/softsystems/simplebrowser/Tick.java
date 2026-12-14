package com.softsystems.simplebrowser;

import bitwig.obf.BVh;
import bitwig.obf.rp2;

/**
 * A menu row's tick, for Bitwig's own tick rows (6.1.10 {@code dMg.sxw(String, Runnable, rp2)}),
 * which keep the labels lined up whether ticked or not. The value is fixed: menus are built afresh
 * on every right-click, and the row's action changes the setting itself. Not observable, so the
 * row reads it once (dLw.sxw(rp2)).
 */
final class Tick implements rp2 {
    private final boolean on;

    Tick(boolean on) {
        this.on = on;
    }

    @Override
    public boolean getBoolValue() {
        return on;
    }

    @Override
    public void setBoolValue(boolean value) {
        // the row's action changes the setting
    }

    @Override
    public Object getValue() {
        return on;
    }

    @Override
    public boolean isSettable() {
        return true; // so the row isn't shown as disabled
    }

    @Override
    public void setValue(Object value) {
        // as setBoolValue
    }

    @Override
    public boolean isObservable() {
        return false;
    }

    @Override
    public void addListener(BVh listener) {
    }

    @Override
    public void removeListener(BVh listener) {
    }
}
