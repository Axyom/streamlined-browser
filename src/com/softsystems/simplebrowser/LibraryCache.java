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
import com.softsystems.simplebrowser.model.CompleteListing;
import com.softsystems.simplebrowser.model.Formats;

/**
 * The library items each category shows, asked of Bitwig's library through Framework: Browser
 * and kept for the session, so switching categories is instant. Categories that ask for the same
 * kinds (Instruments, Audio FX and Note FX all read "devices") share one query. Asking again with
 * {@code refresh} reads the library afresh (new plug-ins, new samples). UI thread only: the
 * framework delivers results on the UI thread.
 *
 * Bitwig answers a listing that its search index serves (devices, plug-ins) with at most
 * {@link #CAP} items; such a listing is completed by searches (CompleteListing).
 */
final class LibraryCache {
    private static final Map<Set<String>, List<IndexHit>> BY_KINDS = new HashMap<>();
    private static final Map<Set<String>, List<Consumer<List<IndexHit>>>> WAITING = new HashMap<>();
    /**
     * The most items Bitwig 6.1.10 returns for a query its search index serves, whatever the limit
     * asked: measured 2026-12-14 (plug-ins: 500 for a limit of 500, 1000 for 1000, 1001 for 1002 and
     * for 100000; devices: 1001 for 5000). Presets (4815) and samples (100000) listings aren't capped.
     */
    static final int CAP = 1001;
    /** Searches that complete a capped listing: prefixes up to this long, at most this many searches. */
    private static final int MAX_PREFIX = 3, SEARCH_BUDGET = 400;
    private static final Set<Set<String>> CAPPED = new java.util.HashSet<>();

    private LibraryCache() {
    }

    /** True if the category's kinds still may miss items: Bitwig's cap, not fully worked around. */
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
            if (hits.size() == CAP && category.limit > CAP) {
                SimpleBrowser.MOD.log("library " + category.kinds + ": the listing stopped at " + CAP + "; completing it by searches");
                CompleteListing.run(hits,
                        (text, answer) -> panel.searchLibrary(category.kinds, text, category.limit, () -> false, answer),
                        CAP, MAX_PREFIX, SEARCH_BUDGET, result -> {
                            if (result.complete()) CAPPED.remove(category.kinds);
                            else CAPPED.add(category.kinds);
                            SimpleBrowser.MOD.log("library " + category.kinds + ": " + result.searches() + " searches found "
                                    + result.items().size() + " items" + (result.complete() ? "" : "; may still miss items (capped: "
                                    + result.stillCapped() + ")"));
                            loaded(category, result.items(), started);
                        });
            } else {
                CAPPED.remove(category.kinds);
                loaded(category, hits, started);
            }
        });
    }

    private static void loaded(Category category, List<IndexHit> hits, long started) {
        if (!hits.isEmpty()) BY_KINDS.put(category.kinds, hits); // empty may be a failed query: ask again next time
        SimpleBrowser.MOD.log("library " + category.kinds + ": " + hits.size() + " items (limit " + category.limit + ") in "
                + (System.nanoTime() - started) / 1_000_000 + " ms; " + breakdown(hits));
        List<Consumer<List<IndexHit>>> callbacks = WAITING.remove(category.kinds);
        if (callbacks != null) for (Consumer<List<IndexHit>> c : callbacks) c.accept(hits);
    }

    private static List<IndexHit> filter(Category category, List<IndexHit> all) {
        List<IndexHit> shown = new ArrayList<>();
        for (IndexHit hit : all) if (category.kinds.contains(hit.kind()) && category.shows.test(hit)) shown.add(hit);
        return category == Category.PLUGINS ? Formats.best(shown) : shown;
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
