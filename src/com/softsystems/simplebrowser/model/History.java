package com.softsystems.simplebrowser.model;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Where the list has been, for back and forward: sidebar node ids, the newest last. */
public final class History {
    public static final int MAX = 100;

    private final List<String> entries = new ArrayList<>();
    private int at = -1;

    /** Records a visit: the forward entries go, as in a web browser. Visiting the current entry again does nothing. */
    public void visit(String id) {
        if (at >= 0 && entries.get(at).equals(id)) return;
        while (entries.size() > at + 1) entries.remove(entries.size() - 1);
        entries.add(id);
        if (entries.size() > MAX) entries.remove(0);
        at = entries.size() - 1;
    }

    /** The entry before the current one that {@code exists}, or null; it becomes the current one. */
    public String back(Predicate<String> exists) {
        for (int i = at - 1; i >= 0; i--) {
            if (exists.test(entries.get(i))) {
                at = i;
                return entries.get(i);
            }
        }
        return null;
    }

    /** The entry after the current one that {@code exists}, or null; it becomes the current one. */
    public String forward(Predicate<String> exists) {
        for (int i = at + 1; i < entries.size(); i++) {
            if (exists.test(entries.get(i))) {
                at = i;
                return entries.get(i);
            }
        }
        return null;
    }

    public boolean canBack() {
        return at > 0;
    }

    public boolean canForward() {
        return at < entries.size() - 1;
    }
}
