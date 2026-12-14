package com.softsystems.simplebrowser.model;

import java.util.List;

import bml.browser.IndexHit;

/** One open group of the list: a title (a vendor, a device category, a folder) and its items, sorted by name. */
public record Group(String title, List<IndexHit> items) {
    public Group {
        items = List.copyOf(items);
    }
}
