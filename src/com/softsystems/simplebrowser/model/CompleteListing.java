package com.softsystems.simplebrowser.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import bml.browser.IndexHit;

/**
 * Completes a listing that Bitwig's library cut short. Queries that Bitwig's search index serves
 * (devices, plug-ins) return at most {@code cap} items, whatever limit is asked (1001, measured
 * on 6.1.10). A search by text has the same cap, but narrows: so this searches every first
 * character, splits each search that still reaches the cap into longer prefixes, and merges what
 * comes back, by key.
 *
 * Searches run all at once; Bitwig answers them in any order. What stays reachable only through a
 * search that reaches the cap at the longest prefix, or past the query budget, may be missing:
 * the result names those prefixes.
 */
public final class CompleteListing {
    /** One search of the library by text, with the kinds and limit of the listing it completes. */
    public interface Library {
        void search(String text, Consumer<List<IndexHit>> done);
    }

    /** All items found; the searches asked; the prefixes that still reached the cap (none: complete). */
    public record Result(List<IndexHit> items, int searches, List<String> stillCapped) {
        public boolean complete() {
            return stillCapped.isEmpty();
        }
    }

    /** The first characters searched; a letter or digit seen first in a name is searched too. */
    public static final String CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";

    private final Library library;
    private final int cap;
    private final int maxPrefix;
    private final int budget;
    private final Consumer<Result> done;
    private final Map<String, IndexHit> byKey = new LinkedHashMap<>();
    private final Set<String> asked = new HashSet<>();
    private final List<String> stillCapped = new ArrayList<>();
    private int pending;
    private boolean finished;

    private CompleteListing(Library library, int cap, int maxPrefix, int budget, Consumer<Result> done) {
        this.library = library;
        this.cap = cap;
        this.maxPrefix = maxPrefix;
        this.budget = budget;
        this.done = done;
    }

    /**
     * Starts the searches; {@code done} gets the merged items once every search has answered (at
     * once, if the library answers at once).
     *
     * @param first     what the plain listing returned (it is kept, and its names give extra first characters)
     * @param maxPrefix the longest prefix searched
     * @param budget    the most searches asked
     */
    public static void run(List<IndexHit> first, Library library, int cap, int maxPrefix, int budget, Consumer<Result> done) {
        CompleteListing c = new CompleteListing(library, cap, maxPrefix, budget, done);
        c.pending++; // held until every first search is asked, so a library that answers at once can't finish early
        c.add(first);
        for (char ch : CHARS.toCharArray()) c.ask(String.valueOf(ch));
        c.pending--;
        c.finishIfDone();
    }

    private void ask(String prefix) {
        if (asked.contains(prefix)) return;
        if (asked.size() >= budget) {
            if (!stillCapped.contains("(budget)")) stillCapped.add("(budget)");
            return;
        }
        asked.add(prefix);
        pending++;
        library.search(prefix, hits -> answered(prefix, hits));
    }

    private void answered(String prefix, List<IndexHit> hits) {
        add(hits);
        if (hits.size() >= cap) {
            if (prefix.length() < maxPrefix) {
                for (char ch : CHARS.toCharArray()) ask(prefix + ch);
            } else {
                stillCapped.add(prefix);
            }
        }
        pending--;
        finishIfDone();
    }

    /** Keeps the new items, and searches a first letter not searched yet (an accented one, say). */
    private void add(List<IndexHit> hits) {
        for (IndexHit hit : hits) {
            byKey.putIfAbsent(key(hit), hit);
            String name = hit.name() == null ? "" : hit.name().trim();
            if (!name.isEmpty() && Character.isLetterOrDigit(name.codePointAt(0))) {
                String first = new String(Character.toChars(name.codePointAt(0))).toLowerCase(Locale.ROOT);
                if (CHARS.indexOf(first) < 0) ask(first);
            }
        }
    }

    private void finishIfDone() {
        if (pending > 0 || finished) return;
        finished = true;
        done.accept(new Result(new ArrayList<>(byKey.values()), asked.size(), List.copyOf(stillCapped)));
    }

    /** What tells two library items apart: the library's key, or kind, file and name without one. */
    public static String key(IndexHit hit) {
        if (hit.key() != null && !hit.key().isEmpty()) return hit.key();
        return hit.kind() + '|' + hit.file() + '|' + hit.name();
    }
}
