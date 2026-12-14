package com.softsystems.simplebrowser.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import bml.browser.IndexHit;

/**
 * How the list shows a node's items, for every node: in groups or as one flat list, with groups
 * that can fold or are always open, sorted by name or by use.
 */
public record ListOptions(boolean grouped, boolean alwaysOpen, Sort sort) {
    public enum Sort {
        NAME, MOST_USED
    }

    public static final ListOptions DEFAULT = new ListOptions(true, false, Sort.NAME);

    public ListOptions withGrouped(boolean on) {
        return new ListOptions(on, alwaysOpen, sort);
    }

    public ListOptions withAlwaysOpen(boolean on) {
        return new ListOptions(grouped, on, sort);
    }

    public ListOptions withSort(Sort s) {
        return new ListOptions(grouped, alwaysOpen, s);
    }

    /**
     * The groups as these options show them. Not grouped: one group, titled {@code flatTitle},
     * with every item once. Each group's items sorted by name, or by use (most first, then the
     * most recent, then by name).
     */
    public List<Group> arrange(List<Group> groups, Usage usage, String flatTitle) {
        Comparator<IndexHit> byName = Comparator.comparing(h -> Names.display(h).toLowerCase(Locale.ROOT));
        Comparator<IndexHit> order = sort == Sort.MOST_USED && usage != null
                ? Comparator.<IndexHit>comparingInt(h -> -usage.count(h)).thenComparing(h -> -usage.last(h)).thenComparing(byName)
                : byName;
        List<Group> out = new ArrayList<>();
        if (!grouped) {
            Map<String, IndexHit> all = new LinkedHashMap<>();
            for (Group g : groups) for (IndexHit h : g.items()) all.putIfAbsent(CompleteListing.key(h), h);
            if (all.isEmpty()) return out;
            List<IndexHit> items = new ArrayList<>(all.values());
            items.sort(order);
            out.add(new Group(flatTitle, items));
            return out;
        }
        for (Group g : groups) {
            List<IndexHit> items = new ArrayList<>(g.items());
            items.sort(order);
            out.add(new Group(g.title(), items));
        }
        return out;
    }
}
