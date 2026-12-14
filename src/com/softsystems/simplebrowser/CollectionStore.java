package com.softsystems.simplebrowser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import com.softsystems.simplebrowser.model.Collections;

/**
 * The user's collections, shared by every open Simple Browser and kept in collections.json in the
 * mod's data folder (the "data" resource, which BML preserves across updates). Read on first
 * use, written after every change. UI thread only.
 *
 * A file that can't be read is never written over: it is moved aside as
 * collections.unreadable-<time>.json on the first change, and the log says so.
 */
final class CollectionStore {
    private static final String FILE = "collections.json";
    private static final List<Runnable> LISTENERS = new ArrayList<>();
    private static Collections collections;
    private static boolean unreadable;

    private CollectionStore() {
    }

    static Collections get() {
        if (collections == null) collections = load();
        return collections;
    }

    /** Called after each change to the collections: saves them, then tells every open browser. */
    static void changed() {
        save();
        for (Runnable listener : List.copyOf(LISTENERS)) {
            try {
                listener.run();
            } catch (Throwable t) {
                SimpleBrowser.MOD.log("updating a browser after a change of collections failed", t);
            }
        }
    }

    static void listen(Runnable listener) {
        LISTENERS.add(listener);
    }

    static void unlisten(Runnable listener) {
        LISTENERS.remove(listener);
    }

    private static Path file() {
        return SimpleBrowser.MOD.resource("data").resolve(FILE);
    }

    private static Collections load() {
        Path f = null;
        try {
            f = file();
            if (!Files.exists(f)) return new Collections();
            Collections read = Collections.fromJson(Files.readString(f));
            SimpleBrowser.MOD.log("collections: " + read.all().size() + " read from " + f);
            return read;
        } catch (Throwable t) {
            unreadable = true;
            SimpleBrowser.MOD.log("collections: couldn't read " + f + "; it is kept, and moved aside on the first change", t);
            return new Collections();
        }
    }

    private static void save() {
        if (collections == null) return;
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            if (unreadable && Files.exists(f)) {
                Path aside = f.resolveSibling("collections.unreadable-" + System.currentTimeMillis() + ".json");
                Files.move(f, aside);
                SimpleBrowser.MOD.log("collections: the unreadable file was moved to " + aside);
            }
            unreadable = false;
            Path tmp = f.resolveSibling(FILE + ".tmp");
            Files.writeString(tmp, collections.toJson());
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Throwable t) {
            SimpleBrowser.MOD.log("collections: saving failed", t);
        }
    }
}
