package com.softsystems.simplebrowser;

import java.util.ArrayList;
import java.util.List;

import com.softsystems.simplebrowser.model.Appearance;

/** The sidebar's icons and collection colours, kept in appearance.json (DataFiles). Shared by every Simple Browser; UI thread only. */
final class AppearanceStore {
    private static final String FILE = "appearance.json";
    private static final List<Runnable> LISTENERS = new ArrayList<>();
    private static Appearance appearance;

    private AppearanceStore() {
    }

    static Appearance get() {
        if (appearance == null) appearance = DataFiles.read(FILE, Appearance::fromJson, Appearance::new);
        return appearance;
    }

    /** Saves after a change and tells every open Simple Browser. */
    static void changed() {
        DataFiles.write(FILE, get().toJson());
        for (Runnable r : List.copyOf(LISTENERS)) r.run();
    }

    static void listen(Runnable r) {
        LISTENERS.add(r);
    }

    static void unlisten(Runnable r) {
        LISTENERS.remove(r);
    }
}
