package com.softsystems.simplebrowser.model;

import java.util.regex.Pattern;

import bml.browser.IndexHit;

/**
 * The name to show for an item. Bitwig's library gives some names with the file's ending
 * ("v1 Clap.bwdevice"); Bitwig's own document endings are left out. Audio files keep theirs.
 */
public final class Names {
    private static final Pattern BITWIG_ENDING = Pattern.compile("\\.(bw[a-z]+|multisample)$", Pattern.CASE_INSENSITIVE);

    private Names() {
    }

    public static String display(IndexHit hit) {
        return display(hit.name());
    }

    public static String display(String name) {
        if (name == null) return "";
        String shown = BITWIG_ENDING.matcher(name).replaceFirst("");
        return shown.isBlank() ? name : shown;
    }
}
