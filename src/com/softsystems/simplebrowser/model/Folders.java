package com.softsystems.simplebrowser.model;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import bml.browser.IndexHit;

/**
 * What a folder in Places shows: the files Bitwig can use, as library-like items (the framework
 * inserts, drags and previews a file's item by its path), and its subfolders. Plain Java; reads
 * the disk, so callers keep it off Bitwig's UI thread.
 */
public final class Folders {
    /** At most this many files in one listing; the rest are left out (and said so). */
    public static final int MAX_FILES = 5000;

    /** File endings Bitwig can use, and the kind of item each is (Bitwig's kind names where they exist). */
    private static final Map<String, String> KINDS = Map.ofEntries(
            Map.entry("wav", "samples"), Map.entry("wave", "samples"), Map.entry("aif", "samples"), Map.entry("aiff", "samples"),
            Map.entry("flac", "samples"), Map.entry("mp3", "samples"), Map.entry("ogg", "samples"), Map.entry("wv", "samples"),
            Map.entry("bwclip", "clips"), Map.entry("mid", "clips"), Map.entry("midi", "clips"),
            Map.entry("bwpreset", "presets"), Map.entry("vstpreset", "presets"), Map.entry("fxp", "presets"), Map.entry("fxb", "presets"),
            Map.entry("multisample", "multisamples"), Map.entry("sfz", "multisamples"), Map.entry("sf2", "multisamples"),
            Map.entry("bwdevice", "devices"), Map.entry("bwmodulator", "modulators"));

    /** A folder's listing: groups of items (its own files, then each subfolder's) and whether files were left out. */
    public record Contents(List<Group> groups, boolean capped) {
    }

    private static final Comparator<File> BY_NAME = Comparator.comparing(f -> f.getName().toLowerCase(Locale.ROOT));

    private Folders() {
    }

    /** The kind of item a file is, or null when Bitwig can't use it. */
    public static String kindOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? null : KINDS.get(fileName.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    /** The folder's subfolders, by name; hidden ones (starting with a dot) left out. Empty when it can't be read. */
    public static List<File> subfolders(File dir) {
        File[] all = dir.listFiles(f -> f.isDirectory() && !f.isHidden() && !f.getName().startsWith("."));
        List<File> out = all == null ? new ArrayList<>() : new ArrayList<>(List.of(all));
        out.sort(BY_NAME);
        return out;
    }

    /**
     * The folder's own files, as a group titled with its name, then one group per subfolder with
     * that subfolder's own files (deeper folders show when chosen). Groups without files are left out.
     */
    public static Contents contents(File dir) {
        List<Group> groups = new ArrayList<>();
        int[] left = {MAX_FILES};
        boolean capped = addFiles(groups, dir.getName(), dir, left);
        for (File sub : subfolders(dir)) {
            if (capped) break;
            capped = addFiles(groups, sub.getName(), sub, left);
        }
        return new Contents(groups, capped);
    }

    /** Adds the folder's usable files as a group; true when the cap was reached. */
    private static boolean addFiles(List<Group> groups, String title, File dir, int[] left) {
        File[] all = dir.listFiles(f -> f.isFile() && !f.getName().startsWith(".") && kindOf(f.getName()) != null);
        if (all == null || all.length == 0) return false;
        List<File> files = new ArrayList<>(List.of(all));
        files.sort(BY_NAME);
        boolean capped = files.size() > left[0];
        if (capped) files = files.subList(0, left[0]);
        left[0] -= files.size();
        List<IndexHit> items = new ArrayList<>(files.size());
        for (File f : files) items.add(new IndexHit(f, f.getName(), kindOf(f.getName())));
        if (!items.isEmpty()) groups.add(new Group(title, items));
        return capped || left[0] == 0;
    }
}
