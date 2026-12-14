package com.softsystems.simplebrowser;

import java.util.ArrayList;
import java.util.List;

import com.softsystems.simplebrowser.model.Collections;

/**
 * The user's collections, shared by every open Simple Browser and kept in collections.json in
 * the mod's data folder (DataFiles). Read on first use, written after every change. UI thread only.
 */
final class CollectionStore {
    private static final String FILE = "collections.json";
    private static final List<Runnable> LISTENERS = new ArrayList<>();
    private static Collections collections;

    private CollectionStore() {
    }

    static Collections get() {
        if (collections == null) collections = DataFiles.read(FILE, Collections::fromJson, Collections::new);
        return collections;
    }

    /** Called after each change to the collections: saves them, then tells every open browser. */
    static void changed() {
        if (collections != null) DataFiles.write(FILE, collections.toJson());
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
}
