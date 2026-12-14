package com.softsystems.simplebrowser.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import bml.browser.IndexHit;

/**
 * How often, and when last, each item was inserted or dragged from Simple Browser. Bitwig keeps
 * no use counts a mod can read, so these count only what happens here. Plain Java: UsageStore
 * keeps it as JSON in the mod's data folder.
 */
public final class Usage {
    public static final int VERSION = 1;

    private record Entry(int count, long last) {
    }

    private final Map<String, Entry> byKey = new LinkedHashMap<>();

    /** Counts one use of the item, at {@code now} (milliseconds). */
    public void record(IndexHit hit, long now) {
        byKey.merge(CompleteListing.key(hit), new Entry(1, now), (a, b) -> new Entry(a.count + 1, Math.max(a.last, now)));
    }

    public int count(IndexHit hit) {
        Entry e = byKey.get(CompleteListing.key(hit));
        return e == null ? 0 : e.count;
    }

    /** When the item was last used (milliseconds), or 0. */
    public long last(IndexHit hit) {
        Entry e = byKey.get(CompleteListing.key(hit));
        return e == null ? 0 : e.last;
    }

    public void clear() {
        byKey.clear();
    }

    public String toJson() {
        Map<String, Object> top = new LinkedHashMap<>();
        top.put("version", VERSION);
        List<Object> items = new ArrayList<>();
        for (Map.Entry<String, Entry> e : byKey.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key", e.getKey());
            item.put("count", e.getValue().count);
            item.put("last", e.getValue().last);
            items.add(item);
        }
        top.put("items", items);
        return Json.write(top);
    }

    /** Reads what toJson wrote; entries that can't be read are skipped. */
    public static Usage fromJson(String text) {
        Object parsed = Json.parse(text);
        if (!(parsed instanceof Map<?, ?> top) || !(top.get("items") instanceof List<?> items)) {
            throw new IllegalArgumentException("not a use-count file");
        }
        Usage u = new Usage();
        for (Object o : items) {
            if (!(o instanceof Map<?, ?> m) || !(m.get("key") instanceof String key) || key.isEmpty()) continue;
            int count = m.get("count") instanceof Number n ? n.intValue() : 0;
            long last = m.get("last") instanceof Number n ? n.longValue() : 0;
            if (count > 0) u.byKey.put(key, new Entry(count, last));
        }
        return u;
    }
}
