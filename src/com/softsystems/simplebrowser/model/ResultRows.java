package com.softsystems.simplebrowser.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import bml.browser.IndexHit;

/**
 * The list's rows: each group's header, then its items unless the group is folded. Keeps the
 * selection (one item, by its library key, so it survives folding and reloads) and answers which
 * group a row belongs to (for the header pinned at the top while scrolling).
 */
public final class ResultRows {
    public sealed interface Row permits Header, Entry {
        int group();
    }

    public record Header(int group, String title, int count, boolean folded) implements Row {
    }

    public record Entry(int group, IndexHit hit) implements Row {
    }

    private List<Group> groups = List.of();
    private Set<String> folded = new java.util.HashSet<>();
    private final List<Row> rows = new ArrayList<>();
    private final List<Integer> headerRows = new ArrayList<>(); // row index of each group's header
    private String selectedKey;
    private boolean headers = true;

    /**
     * Shows these groups. {@code folded} holds the titles of folded groups; it is kept and changed
     * in place, so the caller can keep one set per sidebar node.
     */
    public void set(List<Group> groups, Set<String> folded) {
        set(groups, folded, true);
    }

    /** As {@link #set(List, Set)}; without {@code headers} the items follow each other with no header rows, and nothing folds. */
    public void set(List<Group> groups, Set<String> folded, boolean headers) {
        this.groups = List.copyOf(groups);
        this.folded = folded;
        this.headers = headers;
        rebuild();
    }

    public List<Row> rows() {
        return rows;
    }

    public List<Group> groups() {
        return groups;
    }

    public int itemCount() {
        int n = 0;
        for (Group g : groups) n += g.items().size();
        return n;
    }

    /** Folds or unfolds the group of a header row. */
    public void toggle(int row) {
        if (row < 0 || row >= rows.size() || !(rows.get(row) instanceof Header h)) return;
        if (!folded.remove(h.title())) folded.add(h.title());
        rebuild();
    }

    /** The row of the given group's header; -1 when there is none (no such group, or no headers). */
    public int headerRow(int group) {
        return group < 0 || group >= headerRows.size() ? -1 : headerRows.get(group);
    }

    /** The selected item's row, or -1 when there is none or its group is folded. */
    public int selected() {
        if (selectedKey == null) return -1;
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i) instanceof Entry e && e.hit().key().equals(selectedKey)) return i;
        }
        return -1;
    }

    public IndexHit selectedHit() {
        int row = selected();
        return row < 0 ? null : ((Entry) rows.get(row)).hit();
    }

    /** Selects an item row; a header row or an index out of range clears the selection. */
    public void select(int row) {
        selectedKey = row >= 0 && row < rows.size() && rows.get(row) instanceof Entry e ? e.hit().key() : null;
    }

    /**
     * Moves the selection by {@code delta} items, skipping headers and folded groups, stopping at
     * the first and last item. With no selection, down selects the first item and up the last.
     * Returns the selected row, or -1 when the list shows no item.
     */
    public int move(int delta) {
        List<Integer> items = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) if (rows.get(i) instanceof Entry) items.add(i);
        if (items.isEmpty()) return -1;
        int at = items.indexOf(selected());
        int next = at < 0 ? (delta > 0 ? 0 : items.size() - 1) : Math.max(0, Math.min(items.size() - 1, at + delta));
        select(items.get(next));
        return items.get(next);
    }

    private void rebuild() {
        rows.clear();
        headerRows.clear();
        for (int g = 0; g < groups.size(); g++) {
            Group group = groups.get(g);
            if (!headers) {
                headerRows.add(-1);
                for (IndexHit hit : group.items()) rows.add(new Entry(g, hit));
                continue;
            }
            boolean isFolded = folded.contains(group.title());
            headerRows.add(rows.size());
            rows.add(new Header(g, group.title(), group.items().size(), isFolded));
            if (!isFolded) for (IndexHit hit : group.items()) rows.add(new Entry(g, hit));
        }
    }
}
