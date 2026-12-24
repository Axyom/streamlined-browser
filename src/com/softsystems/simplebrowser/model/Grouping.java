package com.softsystems.simplebrowser.model;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

import bml.browser.IndexHit;

/**
 * How a list of library items splits into open groups. Each grouping names an item's group; items
 * whose group is unknown go to a last group named {@link #OTHER}. Groups sort by title, ignoring
 * case (titles that differ only in case merge), and items within a group by name.
 */
public final class Grouping {
    public static final String OTHER = "Other";
    /** The titles {@link #byDeviceType} gives. */
    static final List<String> DEVICE_TYPES = List.of("Instruments", "Audio FX", "Note FX");

    private Grouping() {
    }

    /** By Bitwig's device category from the library index (Synth, Dynamics, ...). */
    public static String byCategory(IndexHit hit) {
        return hit.category();
    }

    /** By a plug-in's vendor. */
    public static String byVendor(IndexHit hit) {
        return hit.vendor();
    }

    /** By what a device or plug-in is: Instruments, Audio FX, Note FX. */
    public static String byDeviceType(IndexHit hit) {
        return switch (hit.deviceType()) {
            case "instrument" -> "Instruments";
            case "audio" -> "Audio FX";
            case "note", "note_detector" -> "Note FX";
            default -> "";
        };
    }

    /** By the name of the folder holding the item's file (a preset's device, a sample pack's folder). */
    public static String byFolder(IndexHit hit) {
        File file = hit.file();
        File parent = file == null ? null : file.getParentFile();
        return parent == null ? "" : parent.getName();
    }

    /** Splits the items into groups by {@code groupOf}, as described in the class comment. */
    public static List<Group> group(List<IndexHit> items, Function<IndexHit, String> groupOf) {
        Map<String, List<IndexHit>> byTitle = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        List<IndexHit> other = new ArrayList<>();
        for (IndexHit hit : items) {
            String title = groupOf.apply(hit);
            if (title == null || title.isBlank()) other.add(hit);
            else byTitle.computeIfAbsent(title.strip(), t -> new ArrayList<>()).add(hit);
        }
        List<Group> groups = new ArrayList<>(byTitle.size() + 1);
        byTitle.forEach((title, hits) -> groups.add(new Group(title, sorted(hits))));
        if (!other.isEmpty()) groups.add(new Group(OTHER, sorted(other)));
        return groups;
    }

    /** One group holding every item, for a leaf of the sidebar. */
    public static List<Group> single(String title, List<IndexHit> items) {
        return items.isEmpty() ? List.of() : List.of(new Group(title, sorted(new ArrayList<>(items))));
    }

    static final Comparator<IndexHit> BY_NAME =
            Comparator.comparing((IndexHit h) -> Names.display(h), String.CASE_INSENSITIVE_ORDER).thenComparing(IndexHit::key);

    private static List<IndexHit> sorted(List<IndexHit> hits) {
        hits.sort(BY_NAME);
        return hits;
    }
}
