package com.softsystems.simplebrowser;

import bml.browser.IndexHit;
import com.softsystems.simplebrowser.model.Usage;

/** How often each item was inserted or dragged from Simple Browser, kept in usage.json (DataFiles). UI thread only. */
final class UsageStore {
    private static final String FILE = "usage.json";
    private static Usage usage;

    private UsageStore() {
    }

    static Usage get() {
        if (usage == null) usage = DataFiles.read(FILE, Usage::fromJson, Usage::new);
        return usage;
    }

    static void record(IndexHit hit) {
        get().record(hit, System.currentTimeMillis());
        DataFiles.write(FILE, usage.toJson());
    }

    static void clear() {
        get().clear();
        DataFiles.write(FILE, usage.toJson());
    }
}
