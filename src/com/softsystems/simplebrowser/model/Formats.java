package com.softsystems.simplebrowser.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import bml.browser.IndexHit;

/**
 * Shows a plug-in once when it is installed in several formats: CLAP, else VST3, else VST2. Formats
 * belong together when the vendor and the name match. Within one format only copies with the same
 * plug-in ID (32-bit and 64-bit, or two files) count as one, the 64-bit one first: anything else
 * that shares a name stays listed.
 */
public final class Formats {
    private static final List<String> BEST_FIRST = List.of("clap", "vst3", "vst2");
    /** How some names tell their 64-bit and 32-bit builds apart: "ABL3(x64)", "pitchproof-x64". */
    private static final Pattern BUILD = Pattern.compile("[\\s_-]*\\(?x(64|86)\\)?$");
    private static final Pattern IS_64 = Pattern.compile("x64|[-_ ]64"), IS_32 = Pattern.compile("x86|[-_ ]32");

    private Formats() {
    }

    /** The plug-ins, each in its best format, in the order given. */
    public static List<IndexHit> best(List<IndexHit> plugins) {
        Map<List<String>, List<IndexHit>> same = new LinkedHashMap<>();
        for (IndexHit hit : plugins) same.computeIfAbsent(identity(hit), k -> new ArrayList<>()).add(hit);
        Set<String> kept = new HashSet<>();
        for (List<IndexHit> copies : same.values()) {
            int format = copies.stream().mapToInt(Formats::rank).min().getAsInt();
            Map<String, IndexHit> byId = new LinkedHashMap<>();
            copies.stream().filter(h -> rank(h) == format).sorted(Comparator.comparingInt(Formats::build)).forEach(h -> byId.putIfAbsent(id(h), h));
            for (IndexHit hit : byId.values()) kept.add(hit.key());
        }
        return plugins.stream().filter(h -> kept.contains(h.key())).toList();
    }

    private static List<String> identity(IndexHit hit) {
        String name = hit.name().strip().toLowerCase(Locale.ROOT), bare = BUILD.matcher(name).replaceFirst("");
        return List.of(hit.vendor().strip().toLowerCase(Locale.ROOT), bare.isEmpty() ? name : bare);
    }

    private static int rank(IndexHit hit) {
        int rank = BEST_FIRST.indexOf(hit.format().toLowerCase(Locale.ROOT));
        return rank < 0 ? BEST_FIRST.size() : rank;
    }

    /** The plug-in's ID: Bitwig's key is the file's path, a line break and the ID. Without one, the key. */
    private static String id(IndexHit hit) {
        return hit.key().substring(hit.key().indexOf('\n') + 1);
    }

    /** 0 for a 64-bit file, 2 for a 32-bit one, 1 when its path doesn't say. */
    private static int build(IndexHit hit) {
        String path = hit.key().split("\n", 2)[0].toLowerCase(Locale.ROOT).replace("program files (x86)", "");
        return IS_64.matcher(path).find() ? 0 : IS_32.matcher(path).find() ? 2 : 1;
    }
}
