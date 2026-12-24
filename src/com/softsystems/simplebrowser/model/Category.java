package com.softsystems.simplebrowser.model;

import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import bml.browser.IndexHit;

/**
 * The sidebar's CATEGORIES: which library items each shows and how they group. Clicking a category
 * shows its items as open groups ({@link #groupOf}); its sidebar children are those groups, and
 * clicking one shows that group's items, split again by {@link #subgroupOf} when there is one.
 * Plug-ins group by what they are, or by company when the user asks for that (the {@code companies} arguments).
 * Kinds are Bitwig's library kinds (Framework: Browser's listLibrary names).
 */
public enum Category {
    INSTRUMENTS("Instruments", Set.of("devices"), h -> bitwigDevice(h) && "instrument".equals(h.deviceType()), Grouping::byCategory, null, 5_000),
    AUDIO_FX("Audio FX", Set.of("devices"), h -> bitwigDevice(h) && "audio".equals(h.deviceType()), Grouping::byCategory, null, 5_000),
    NOTE_FX("Note FX", Set.of("devices"), h -> bitwigDevice(h) && h.deviceType().startsWith("note"), Grouping::byCategory, null, 5_000),
    PLUGINS("Plug-ins", Set.of("plugins"), h -> true, Grouping::byDeviceType, null, 20_000),
    PRESETS("Presets", Set.of("presets", "plugin_presets"), h -> true, Grouping::byFolder, null, 100_000),
    SAMPLES("Samples", Set.of("samples"), h -> true, Grouping::byFolder, null, 200_000),
    CLIPS("Clips", Set.of("clips"), h -> true, Grouping::byFolder, null, 50_000);

    public final String label;
    public final Set<String> kinds;
    public final Predicate<IndexHit> shows;
    private final Function<IndexHit, String> groupOf;
    private final Function<IndexHit, String> subgroupOf;
    /** The most items asked of the library at once. */
    public final int limit;

    Category(String label, Set<String> kinds, Predicate<IndexHit> shows, Function<IndexHit, String> groupOf,
             Function<IndexHit, String> subgroupOf, int limit) {
        this.label = label;
        this.kinds = kinds;
        this.shows = shows;
        this.groupOf = groupOf;
        this.subgroupOf = subgroupOf;
        this.limit = limit;
    }

    /** How this category's items group. */
    public Function<IndexHit, String> groupOf(boolean companies) {
        return this == PLUGINS && companies ? Grouping::byVendor : groupOf;
    }

    /** How one of this category's groups splits again when clicked in the sidebar; null: one group. */
    public Function<IndexHit, String> subgroupOf(boolean companies) {
        return this == PLUGINS && companies ? Grouping::byDeviceType : subgroupOf;
    }

    /**
     * False for a plug-in group of the other grouping: a company while they aren't shown, or a
     * device type while they are. Such ids stay in the history and the saved last node.
     */
    public static boolean available(String nodeId, boolean companies) {
        String group = groupOfNode(nodeId);
        if (group == null || ofNode(nodeId) != PLUGINS || group.equals(Grouping.OTHER)) return true;
        return companies != Grouping.DEVICE_TYPES.contains(group);
    }

    /** Bitwig's own device, not a plug-in: the library's "devices" query also returns plug-ins. */
    static boolean bitwigDevice(IndexHit hit) {
        return "devices".equals(hit.kind());
    }

    /** The sidebar node id of this category. */
    public String nodeId() {
        return "cat:" + name();
    }

    /** The sidebar node id of one of its groups. */
    public String childId(String groupTitle) {
        return nodeId() + "/" + groupTitle;
    }

    /** The category a node id belongs to, or null. */
    public static Category ofNode(String nodeId) {
        if (nodeId == null || !nodeId.startsWith("cat:")) return null;
        int slash = nodeId.indexOf('/');
        String name = nodeId.substring(4, slash < 0 ? nodeId.length() : slash);
        for (Category c : values()) if (c.name().equals(name)) return c;
        return null;
    }

    /** The group title a child node id names, or null for the category's own node. */
    public static String groupOfNode(String nodeId) {
        int slash = nodeId == null ? -1 : nodeId.indexOf('/');
        return slash < 0 ? null : nodeId.substring(slash + 1);
    }
}
