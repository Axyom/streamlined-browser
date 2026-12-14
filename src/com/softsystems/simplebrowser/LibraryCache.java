package com.softsystems.simplebrowser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

import bml.browser.IndexHit;
import bml.browser.Panel;
import com.softsystems.simplebrowser.model.Category;

/**
 * The library items each category shows, asked of Bitwig's library through Framework: Browser
 * and kept for the session, so switching categories is instant. Categories that ask for the same
 * kinds (Instruments, Audio FX and Note FX all read "devices") share one query. Asking again with
 * {@code refresh} reads the library afresh (new plug-ins, new samples). UI thread only: the
 * framework delivers results on the UI thread.
 */
final class LibraryCache {
    private static final Map<Set<String>, List<IndexHit>> BY_KINDS = new HashMap<>();
    private static final Map<Set<String>, List<Consumer<List<IndexHit>>>> WAITING = new HashMap<>();
    /**
     * Bitwig's library answered every query with at most this many items in the first test, whatever the
     * limit asked (1001 plug-ins; 1001 devices and plug-ins with a limit of 5000). A list of exactly
     * this many is taken as cut short until the cause is known.
     */
    static final int SUSPECTED_CAP = 1001;
    private static final Set<Set<String>> CAPPED = new java.util.HashSet<>();
    private static boolean diagnosed;

    private LibraryCache() {
    }

    /** True if the library's answer for the category's kinds stopped at {@link #SUSPECTED_CAP}. */
    static boolean capped(Category category) {
        return CAPPED.contains(category.kinds);
    }

    /** The category's items if they are already known, else null. */
    static List<IndexHit> known(Category category) {
        List<IndexHit> all = BY_KINDS.get(category.kinds);
        return all == null ? null : filter(category, all);
    }

    /**
     * Calls {@code done} with the category's items, now if known (and not refreshing), else once the
     * library answers. {@code done} is called even if the panel has gone by then: check it there.
     */
    static void load(Panel panel, Category category, boolean refresh, Consumer<List<IndexHit>> done) {
        List<IndexHit> all = refresh ? null : BY_KINDS.get(category.kinds);
        if (all != null) {
            done.accept(filter(category, all));
            return;
        }
        List<Consumer<List<IndexHit>>> waiting = WAITING.get(category.kinds);
        Consumer<List<IndexHit>> deliver = hits -> done.accept(filter(category, hits));
        if (waiting != null) { // a query for these kinds is running: wait for it
            waiting.add(deliver);
            return;
        }
        waiting = new ArrayList<>();
        waiting.add(deliver);
        WAITING.put(category.kinds, waiting);
        long started = System.nanoTime();
        // Never cancelled: the answer fills the cache even if this panel goes meanwhile (and a
        // cancelled query would never call back, leaving these kinds waiting forever). Each
        // callback checks its own panel.
        panel.listLibrary(category.kinds, category.limit, () -> false, hits -> {
            if (!hits.isEmpty()) BY_KINDS.put(category.kinds, hits); // empty may be a failed query: ask again next time
            if (hits.size() == SUSPECTED_CAP && category.limit > SUSPECTED_CAP) {
                CAPPED.add(category.kinds);
                SimpleBrowser.MOD.log("library " + category.kinds + ": exactly " + SUSPECTED_CAP + " items for a limit of "
                        + category.limit + ": probably cut short");
                diagnose(panel);
            } else {
                CAPPED.remove(category.kinds);
            }
            SimpleBrowser.MOD.log("library " + category.kinds + ": " + hits.size() + " items (limit " + category.limit + ") in "
                    + (System.nanoTime() - started) / 1_000_000 + " ms; " + breakdown(hits));
            List<Consumer<List<IndexHit>>> callbacks = WAITING.remove(category.kinds);
            if (callbacks != null) for (Consumer<List<IndexHit>> c : callbacks) c.accept(hits);
        });
    }

    /**
     * Once per session, after a list stopped at the suspected cap: asks the library a few more
     * questions and logs the counts, to tell where the cap comes from (our limit, the query, the
     * kind). Logs only.
     */
    private static void diagnose(Panel panel) {
        if (diagnosed) return;
        diagnosed = true;
        int[] limits = {500, 1000, 1002, 100_000};
        for (int limit : limits) {
            panel.listLibrary(Set.of("plugins"), limit, () -> false,
                    hits -> SimpleBrowser.MOD.log("cap check: listLibrary [plugins] limit " + limit + " gave " + hits.size()));
        }
        for (String kind : List.of("presets", "samples")) {
            panel.listLibrary(Set.of(kind), 100_000, () -> false,
                    hits -> SimpleBrowser.MOD.log("cap check: listLibrary [" + kind + "] limit 100000 gave " + hits.size()));
        }
        for (String text : List.of("a", "e", "pro")) {
            panel.searchLibrary(Set.of("plugins"), text, 100_000, () -> false,
                    hits -> SimpleBrowser.MOD.log("cap check: searchLibrary [plugins] \"" + text + "\" gave " + hits.size()));
        }
        panel.searchIndex(Set.of("samples"), "", 100_000, () -> false,
                hits -> SimpleBrowser.MOD.log("cap check: searchIndex [samples] \"\" gave " + hits.size()));
    }

    private static List<IndexHit> filter(Category category, List<IndexHit> all) {
        List<IndexHit> shown = new ArrayList<>();
        for (IndexHit hit : all) if (category.shows.test(hit)) shown.add(hit);
        return shown;
    }

    /** Counts by kind, format and device type, for the log. */
    private static String breakdown(List<IndexHit> hits) {
        Map<String, Integer> counts = new TreeMap<>();
        for (IndexHit h : hits) {
            String key = h.kind() + (h.format().isEmpty() ? "" : "/" + h.format()) + (h.deviceType().isEmpty() ? "" : "/" + h.deviceType());
            counts.merge(key, 1, Integer::sum);
        }
        return counts.toString();
    }
}
