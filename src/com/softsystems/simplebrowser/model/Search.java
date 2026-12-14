package com.softsystems.simplebrowser.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import bml.browser.IndexHit;

/**
 * Instant search over what the list shows: every word of the query must appear (ignoring case)
 * somewhere in the item's name, its group's title, its vendor, its device category or its format.
 * Groups keep their order and drop the items that don't match; a group with none left is dropped.
 */
public final class Search {
    private Search() {
    }

    /** The query's words, lower case; none for a blank query. */
    public static List<String> words(String query) {
        List<String> words = new ArrayList<>();
        if (query == null) return words;
        for (String w : query.toLowerCase(Locale.ROOT).trim().split("\\s+")) if (!w.isEmpty()) words.add(w);
        return words;
    }

    public static boolean matches(IndexHit hit, String groupTitle, List<String> words) {
        if (words.isEmpty()) return true;
        String text = (Names.display(hit) + ' ' + groupTitle + ' ' + hit.vendor() + ' ' + hit.category() + ' ' + hit.format())
                .toLowerCase(Locale.ROOT);
        for (String w : words) if (!text.contains(w)) return false;
        return true;
    }

    /** The groups with only their matching items; the groups themselves for a blank query. */
    public static List<Group> filter(List<Group> groups, String query) {
        List<String> words = words(query);
        if (words.isEmpty()) return groups;
        List<Group> out = new ArrayList<>();
        for (Group g : groups) {
            List<IndexHit> kept = new ArrayList<>();
            for (IndexHit hit : g.items()) if (matches(hit, g.title(), words)) kept.add(hit);
            if (!kept.isEmpty()) out.add(new Group(g.title(), kept));
        }
        return out;
    }
}
